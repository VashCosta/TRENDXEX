package com.trendvex.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.dto.EvidenceResponse;
import com.trendvex.backend.dto.FindingResponse;
import com.trendvex.backend.dto.IntelligenceReportResponse;
import com.trendvex.backend.dto.RecommendationResponse;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.AnalysisRun;
import com.trendvex.backend.model.EvidenceRecord;
import com.trendvex.backend.model.PerformanceFinding;
import com.trendvex.backend.model.Recommendation;
import com.trendvex.backend.repository.AnalysisRunRepository;
import com.trendvex.backend.repository.EvidenceRepository;
import com.trendvex.backend.repository.FindingRepository;
import com.trendvex.backend.repository.RecommendationRepository;
import com.trendvex.backend.service.PerformanceDiagnosisService.DiagnosedIssue;
import com.trendvex.backend.service.PerformanceDiagnosisService.DiagnosisBundle;
import com.trendvex.backend.service.RootCauseInvestigationService.InvestigatedFinding;
import com.trendvex.backend.service.SocialDataCollectionService.CollectedDataset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class IntelligenceReportService {

    private static final Logger log = LoggerFactory.getLogger(IntelligenceReportService.class);

    private final SocialDataCollectionService collectionService;
    private final PerformanceDiagnosisService diagnosisService;
    private final RootCauseInvestigationService rootCauseService;
    private final RecommendationService recommendationService;
    private final InsightValidationService validationService;
    private final ExperimentPlanningService experimentService;
    private final OutcomeEvaluationService outcomeService;
    private final AnalysisRunRepository runRepository;
    private final EvidenceRepository evidenceRepository;
    private final FindingRepository findingRepository;
    private final RecommendationRepository recommendationRepository;
    private final ObjectMapper objectMapper;

    public IntelligenceReportService(
            SocialDataCollectionService collectionService,
            PerformanceDiagnosisService diagnosisService,
            RootCauseInvestigationService rootCauseService,
            RecommendationService recommendationService,
            InsightValidationService validationService,
            ExperimentPlanningService experimentService,
            OutcomeEvaluationService outcomeService,
            AnalysisRunRepository runRepository,
            EvidenceRepository evidenceRepository,
            FindingRepository findingRepository,
            RecommendationRepository recommendationRepository,
            ObjectMapper objectMapper
    ) {
        this.collectionService = collectionService;
        this.diagnosisService = diagnosisService;
        this.rootCauseService = rootCauseService;
        this.recommendationService = recommendationService;
        this.validationService = validationService;
        this.experimentService = experimentService;
        this.outcomeService = outcomeService;
        this.runRepository = runRepository;
        this.evidenceRepository = evidenceRepository;
        this.findingRepository = findingRepository;
        this.recommendationRepository = recommendationRepository;
        this.objectMapper = objectMapper;
    }

    public IntelligenceReportResponse runIntelligenceAnalysis(String platformFilter) {
        String runId = "RUN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Instant startedAt = Instant.now();
        try {
            return executeIntelligenceRun(runId, startedAt, platformFilter);
        } catch (RuntimeException ex) {
            try {
                evidenceRepository.deleteByAnalysisRunId(runId);
                findingRepository.deleteByAnalysisRunId(runId);
                recommendationRepository.deleteByAnalysisRunId(runId);
            } catch (Exception cleanupEx) {
                log.warn("Failed to clean up partial intelligence run {} (errorType={})",
                        runId, cleanupEx.getClass().getSimpleName());
            }
            throw ex;
        }
    }

    private IntelligenceReportResponse executeIntelligenceRun(String runId, Instant startedAt, String platformFilter) {

        CollectedDataset dataset = collectionService.collect(platformFilter, runId, true);
        DiagnosisBundle bundle = diagnosisService.diagnose(dataset, runId);

        List<String> validationNotes = new ArrayList<>(dataset.qualityReport().warnings());
        int rejectedCount = 0;

        evidenceRepository.saveAll(bundle.evidenceRecords());

        List<PerformanceFinding> savedFindings = new ArrayList<>();
        for (DiagnosedIssue issue : bundle.issues()) {
            InvestigatedFinding investigated = rootCauseService.investigate(issue);

            var check = validationService.validateFinding(
                    issue.symptom(),
                    issue.evidenceIds(),
                    bundle.evidenceByCode(),
                    issue.status(),
                    false,
                    false
            );

            if (!check.valid() && !"INSUFFICIENT_DATA".equals(check.resolvedStatus()) &&
                    !"CONFLICTING_DATA".equals(check.resolvedStatus())) {
                rejectedCount++;
                validationNotes.add("Rejected finding " + issue.findingCode() + ": " + String.join("; ", check.violations()));
                continue;
            }

            PerformanceFinding f = new PerformanceFinding();
            f.setId(UUID.randomUUID().toString());
            f.setFindingCode(issue.findingCode());
            f.setAnalysisRunId(runId);
            f.setPlatform(issue.platform());
            f.setProblemCategory(issue.problemCategory());
            f.setTitle(issue.title());
            f.setSymptom(issue.symptom());
            f.setStatus(check.resolvedStatus());
            f.setConfidence(issue.confidence());
            f.setEvidenceIdsJson(toJson(issue.evidenceIds()));
            f.setPossibleExplanationsJson(toJson(investigated.possibleExplanations()));
            f.setMissingInformationJson(toJson(investigated.missingInformation()));
            f.setMeasurementPeriod(issue.measurementPeriod());
            f.setTestable(issue.testable());
            f.setCreatedAt(Instant.now());
            savedFindings.add(f);
        }
        findingRepository.saveAll(savedFindings);

        var recResult = recommendationService.generateForFindings(runId, savedFindings, bundle.evidenceByCode());
        rejectedCount += recResult.rejectedCount();
        validationNotes.addAll(recResult.validationAuditNotes());
        recommendationRepository.saveAll(recResult.recommendations());

        AnalysisRun run = new AnalysisRun();
        run.setId(runId);
        run.setPlatform(dataset.platformScope());
        run.setAccountId("Workspace Active Accounts");
        run.setStatus(dataset.qualityReport().insufficientSample()
                ? "INSUFFICIENT_DATA"
                : (rejectedCount > 0 || dataset.qualityReport().conflictingRecordsCount() > 0 || dataset.qualityReport().staleRecordsCount() > 0
                ? "COMPLETED_WITH_WARNINGS" : "COMPLETED"));
        run.setSourceMode(dataset.sourceMode());
        run.setRecordsCollected(dataset.items().size());
        run.setEvidenceCount(bundle.evidenceRecords().size());
        run.setFindingsCount(savedFindings.size());
        run.setRecommendationsCount(recResult.recommendations().size());
        run.setRejectedInsightsCount(rejectedCount);
        run.setStaleRecordsCount(dataset.qualityReport().staleRecordsCount());
        run.setConflictingRecordsCount(dataset.qualityReport().conflictingRecordsCount());
        run.setValidationNotesJson(toJson(validationNotes));
        run.setDataCoverageSummary(dataset.qualityReport().validMetricRecords() + " valid / " +
                dataset.qualityReport().totalRecords() + " collected (" + dataset.sourceMode() + ")");
        run.setNextEvaluationDate(LocalDate.now().plusDays(14).toString());
        run.setStartedAt(startedAt);
        run.setCompletedAt(Instant.now());
        runRepository.save(run);

        log.info("Intelligence run {} completed status={} evidence={} findings={} recs={} rejected={}",
                runId, run.getStatus(), run.getEvidenceCount(), run.getFindingsCount(), run.getRecommendationsCount(), rejectedCount);

        return assembleReport(run, bundle.evidenceRecords(), savedFindings, recResult.recommendations());
    }

    public IntelligenceReportResponse getLatestReport() {
        var latestOpt = runRepository.findFirstByOrderByStartedAtDesc();
        if (latestOpt.isEmpty()) {
            return runIntelligenceAnalysis("ALL");
        }
        return getReportByRunId(latestOpt.get().getId());
    }

    public IntelligenceReportResponse getReportByRunId(String runId) {
        AnalysisRun run = runRepository.findById(runId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Analysis run not found: " + runId));
        List<EvidenceRecord> evs = evidenceRepository.findByAnalysisRunIdOrderByEvidenceCodeAsc(runId);
        List<PerformanceFinding> findings = findingRepository.findByAnalysisRunIdOrderByFindingCodeAsc(runId);
        List<Recommendation> recs = recommendationRepository.findByAnalysisRunIdOrderByPriorityScoreDesc(runId);
        return assembleReport(run, evs, findings, recs);
    }

    public RecommendationResponse updateRecommendationDecision(String id, String decision, String notes) {
        Recommendation rec = recommendationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recommendation not found: " + id));
        String clean = decision == null ? "" : decision.trim().toUpperCase();
        if (!"ACCEPTED".equals(clean) && !"REJECTED".equals(clean) && !"PENDING".equals(clean)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Decision must be ACCEPTED, REJECTED, or PENDING.");
        }
        rec.setStatus(clean);
        rec.setFeedbackNotes(notes);
        rec.setUpdatedAt(Instant.now());
        recommendationRepository.save(rec);
        return toRecResponse(rec);
    }

    public Map<String, Object> getOperationalTelemetry() {
        List<AnalysisRun> runs = runRepository.findTop20ByOrderByStartedAtDesc();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total_runs", runs.size());
        out.put("last_run_at", runs.isEmpty() ? null : runs.get(0).getCompletedAt());
        out.put("recent_runs", runs.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("platform", r.getPlatform());
            m.put("status", r.getStatus());
            m.put("source_mode", r.getSourceMode());
            m.put("records_collected", r.getRecordsCollected());
            m.put("evidence_count", r.getEvidenceCount());
            m.put("findings_count", r.getFindingsCount());
            m.put("rejected_insights_count", r.getRejectedInsightsCount());
            m.put("stale_records_count", r.getStaleRecordsCount());
            m.put("conflicting_records_count", r.getConflictingRecordsCount());
            m.put("completed_at", r.getCompletedAt() != null ? r.getCompletedAt().toString() : null);
            return m;
        }).toList());
        out.put("learning_summary", outcomeService.getLearningSummary());
        return out;
    }

    public EvidenceResponse toEvidenceResponse(EvidenceRecord e) {
        EvidenceResponse r = new EvidenceResponse();
        r.setId(e.getId());
        r.setEvidenceId(e.getEvidenceCode());
        r.setPlatform(e.getPlatform());
        r.setMetric(e.getMetric());
        r.setValue(e.getNumericValue() != null ? e.getNumericValue() : e.getTextValue());
        r.setSourceApiField(e.getSourceApiField());
        r.setSource(e.getSource());
        r.setRetrievedAt(e.getRetrievedAt() != null ? e.getRetrievedAt().toString() : null);
        r.setPeriod(e.getMeasurementPeriod());
        r.setSampleSize(e.getSampleSize());
        r.setCalculationMethod(e.getCalculationMethod());
        r.setComparisonBaseline(e.getComparisonBaseline());
        r.setConfidenceLevel(e.getConfidenceLevel());
        r.setStatus(e.getStatus());
        r.setDemo(e.isDemo());
        r.setNotes(e.getNotes());
        return r;
    }

    private IntelligenceReportResponse assembleReport(
            AnalysisRun run,
            List<EvidenceRecord> evs,
            List<PerformanceFinding> findings,
            List<Recommendation> recs
    ) {
        IntelligenceReportResponse res = new IntelligenceReportResponse();
        res.setRunId(run.getId());
        res.setStatus(run.getStatus());
        res.setSourceMode(run.getSourceMode());
        res.setGeneratedAt(run.getCompletedAt() != null ? run.getCompletedAt().toString() : Instant.now().toString());

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("platform_scope", run.getPlatform());
        overview.put("records_evaluated", run.getRecordsCollected());
        overview.put("source_mode", run.getSourceMode());
        res.setAccountOverview(overview);

        Map<String, Object> coverage = new LinkedHashMap<>();
        coverage.put("summary", run.getDataCoverageSummary());
        coverage.put("stale_records", run.getStaleRecordsCount());
        coverage.put("conflicting_records", run.getConflictingRecordsCount());
        coverage.put("evidence_records", evs.size());
        res.setDataCoverage(coverage);

        Map<String, Object> perf = new LinkedHashMap<>();
        for (EvidenceRecord ev : evs) {
            if ("median_views".equals(ev.getMetric()) || "median_engagement_rate_pct".equals(ev.getMetric())) {
                perf.put(ev.getMetric(), ev.getNumericValue());
            }
        }
        res.setPerformanceSummary(perf);

        res.setKeyFindings(findings.stream().map(this::toFindingResponse).toList());
        res.setEvidence(evs.stream().map(this::toEvidenceResponse).toList());

        List<String> explanations = new ArrayList<>();
        List<String> limitations = new ArrayList<>();
        for (PerformanceFinding f : findings) {
            explanations.addAll(parseList(f.getPossibleExplanationsJson()));
            limitations.addAll(parseList(f.getMissingInformationJson()));
        }
        res.setPossibleExplanationsSummary(explanations.stream().distinct().toList());
        res.setConfidenceAndLimitations(limitations.stream().distinct().toList());

        res.setRecommendedActions(recs.stream().map(this::toRecResponse).toList());
        res.setProposedExperiments(experimentService.listExperiments());

        Map<String, Object> hist = new LinkedHashMap<>();
        hist.put("available", false);
        hist.put("note", "Historical multi-period deltas require at least two snapshots separated by comparable windows.");
        res.setHistoricalComparison(hist);

        res.setNextEvaluationDate(run.getNextEvaluationDate());
        res.setRejectedInsightsCount(run.getRejectedInsightsCount());
        res.setValidationAuditNotes(parseList(run.getValidationNotesJson()));
        return res;
    }

    private FindingResponse toFindingResponse(PerformanceFinding f) {
        FindingResponse r = new FindingResponse();
        r.setId(f.getId());
        r.setFindingCode(f.getFindingCode());
        r.setPlatform(f.getPlatform());
        r.setProblemCategory(f.getProblemCategory());
        r.setTitle(f.getTitle());
        r.setSymptom(f.getSymptom());
        r.setStatus(f.getStatus());
        r.setConfidence(f.getConfidence());
        r.setEvidenceIds(parseList(f.getEvidenceIdsJson()));
        r.setPossibleExplanations(parseList(f.getPossibleExplanationsJson()));
        r.setMissingInformation(parseList(f.getMissingInformationJson()));
        r.setMeasurementPeriod(f.getMeasurementPeriod());
        r.setTestable(f.isTestable());
        return r;
    }

    private RecommendationResponse toRecResponse(Recommendation rec) {
        RecommendationResponse r = new RecommendationResponse();
        r.setId(rec.getId());
        r.setFindingId(rec.getFindingId());
        r.setPlatform(rec.getPlatform());
        r.setProblemCategory(rec.getProblemCategory());
        r.setAction(rec.getAction());
        r.setWhyTest(rec.getWhyTest());
        r.setHowToImplement(rec.getHowToImplement());
        r.setPrimaryMetric(rec.getPrimaryMetric());
        r.setSecondaryMetrics(rec.getSecondaryMetrics());
        r.setEvaluationWindow(rec.getEvaluationWindow());
        r.setEvidenceIds(parseList(rec.getEvidenceIdsJson()));
        r.setEvidenceStrength(rec.getEvidenceStrength());
        r.setRelevanceScore(rec.getRelevanceScore());
        r.setPriorityScore(rec.getPriorityScore());
        r.setLearningAdjustmentNote(rec.getLearningAdjustmentNote());
        r.setStatus(rec.getStatus());
        r.setFeedbackNotes(rec.getFeedbackNotes());
        return r;
    }

    private String toJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); } catch (Exception e) { return "[]"; }
    }

    private List<String> parseList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (Exception e) {
            return List.of();
        }
    }
}
