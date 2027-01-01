package com.trendvex.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.model.EvidenceRecord;
import com.trendvex.backend.model.ResearchNote;
import com.trendvex.backend.repository.EvidenceRepository;
import com.trendvex.backend.repository.ResearchNoteRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ResearchIntelligenceService {

    private final GrokClientService grokClient;
    private final GrokToolExecutorService toolExecutor;
    private final SocialDataCollectionService collectionService;
    private final PerformanceDiagnosisService diagnosisService;
    private final InsightValidationService validationService;
    private final EvidenceRepository evidenceRepository;
    private final ResearchNoteRepository researchNoteRepository;
    private final ObjectMapper objectMapper;

    public ResearchIntelligenceService(
            GrokClientService grokClient,
            GrokToolExecutorService toolExecutor,
            SocialDataCollectionService collectionService,
            PerformanceDiagnosisService diagnosisService,
            InsightValidationService validationService,
            EvidenceRepository evidenceRepository,
            ResearchNoteRepository researchNoteRepository,
            ObjectMapper objectMapper
    ) {
        this.grokClient = grokClient;
        this.toolExecutor = toolExecutor;
        this.collectionService = collectionService;
        this.diagnosisService = diagnosisService;
        this.validationService = validationService;
        this.evidenceRepository = evidenceRepository;
        this.researchNoteRepository = researchNoteRepository;
        this.objectMapper = objectMapper;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> investigate(String platformScope, boolean enableWebSearch, boolean enableXSearch) {
        String runId = "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        var collected = collectionService.collect(platformScope, runId, false);
        var bundle = diagnosisService.diagnose(collected, runId);
        evidenceRepository.saveAll(bundle.evidenceRecords());

        Map<String, Object> accountMetrics = toolExecutor.executeTool("getAccountMetrics", Map.of("platform", platformScope));
        Map<String, Object> topContent = toolExecutor.executeTool("getTopPerformingContent", Map.of("platform", platformScope, "limit", 5));
        Map<String, Object> groups = toolExecutor.executeTool("compareContentGroups", Map.of("platform", platformScope));

        Map<String, Object> context = new LinkedHashMap<>();
        context.put("platform_scope", collected.platformScope());
        context.put("source_mode", collected.sourceMode());
        context.put("account_metrics", accountMetrics);
        context.put("top_content", topContent);
        context.put("content_groups", groups);
        context.put("evidence", bundle.evidenceRecords().stream().map(ev -> Map.of(
                "evidence_id", ev.getEvidenceCode(),
                "metric", ev.getMetric(),
                "value", ev.getNumericValue() != null ? ev.getNumericValue() : "UNAVAILABLE",
                "sample_size", ev.getSampleSize(),
                "status", ev.getStatus(),
                "period", ev.getMeasurementPeriod(),
                "source", ev.getSource()
        )).toList());
        context.put("data_quality_warnings", collected.qualityReport().warnings());

        String systemPrompt = """
                You are a friendly, sharp social media growth advisor inside TRENDVEX.
                Write in warm, clear, everyday English that any creator can understand right away.
                Rules:
                - NEVER fabricate metrics, percentages, growth figures, or private retention/CTR/demographics data.
                - NEVER write internal IDs or codes like "EV-001", "median_views", "YOUTUBE_DATA_API", or snake_case terms inside "executive_summary", "explanation", "problem_identified", "possible_explanation", "action_to_test", "metric_to_monitor", "limitations", or "content_gaps".
                - Keep "evidence_ids" populated strictly with matching IDs from the supplied evidence list for backend accuracy checks only.
                - Never claim causation or guaranteed outcomes. Keep sentences short, practical, and encouraging.
                - Return strictly valid JSON with keys:
                  "executive_summary" (string — 2-3 clear human sentences summarizing what's working and the single best next move),
                  "findings" (array of { "finding_id", "type" (VERIFIED_FACT|OBSERVED_PATTERN|HYPOTHESIS|INSUFFICIENT_DATA), "explanation", "evidence_ids" (string[]), "confidence" (HIGH|MEDIUM|LOW), "limitations" }),
                  "recommendations" (array of { "problem_identified", "evidence_ids" (string[]), "possible_explanation", "action_to_test", "metric_to_monitor", "limitations" }),
                  "content_gaps" (array of strings)
                """;

        Map<String, Object> schema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "executive_summary", Map.of("type", "string"),
                        "findings", Map.of("type", "array"),
                        "recommendations", Map.of("type", "array"),
                        "content_gaps", Map.of("type", "array")
                ),
                "required", List.of("executive_summary", "findings", "recommendations", "content_gaps"),
                "additionalProperties", false
        );

        String userPrompt;
        try {
            userPrompt = "Analyze this verified TRENDVEX dataset and produce evidence-backed findings and actionable tests:\n"
                    + objectMapper.writeValueAsString(context);
        } catch (Exception e) {
            userPrompt = context.toString();
        }

        GrokClientService.GrokReasoningResult llmRes = grokClient.reasonWithEvidence(
                systemPrompt, userPrompt, schema, enableWebSearch, enableXSearch, 0.20
        );

        List<Map<String, Object>> validatedFindings = new ArrayList<>();
        List<Map<String, Object>> validatedRecs = new ArrayList<>();
        List<String> rejectedNotes = new ArrayList<>();
        String executiveSummary = "";
        List<String> contentGaps = new ArrayList<>();

        if (llmRes.liveSuccess() && llmRes.structuredOutput() != null) {
            Map<String, Object> so = llmRes.structuredOutput();
            executiveSummary = String.valueOf(so.getOrDefault("executive_summary", ""));

            if (so.get("findings") instanceof List<?> rawFindings) {
                for (Object rf : rawFindings) {
                    if (rf instanceof Map<?, ?> fm) {
                        String explanation = String.valueOf(fm.get("explanation"));
                        List<String> evIds = fm.get("evidence_ids") instanceof List<?> l
                                ? l.stream().map(String::valueOf).toList()
                                : List.of();
                        String reqType = String.valueOf(fm.get("type"));
                        var check = validationService.validateFinding(
                                explanation, evIds, bundle.evidenceByCode(),
                                mapFindingStatus(reqType), false, false
                        );
                        if (check.valid()) {
                            Map<String, Object> copy = new LinkedHashMap<>();
                            fm.forEach((k, v) -> copy.put(String.valueOf(k), v));
                            copy.put("validation_status", check.resolvedStatus());
                            validatedFindings.add(copy);
                        } else {
                            rejectedNotes.add("Rejected AI finding: " + String.join("; ", check.violations()));
                        }
                    }
                }
            }

            if (so.get("recommendations") instanceof List<?> rawRecs) {
                for (Object rr : rawRecs) {
                    if (rr instanceof Map<?, ?> rm) {
                        String action = String.valueOf(rm.get("action_to_test"));
                        List<String> evIds = rm.get("evidence_ids") instanceof List<?> l
                                ? l.stream().map(String::valueOf).toList()
                                : List.of();
                        var check = validationService.validateFinding(
                                action, evIds, bundle.evidenceByCode(),
                                InsightValidationService.STATUS_OBSERVED_PATTERN, true, false
                        );
                        if (check.valid()) {
                            Map<String, Object> copy = new LinkedHashMap<>();
                            rm.forEach((k, v) -> copy.put(String.valueOf(k), v));
                            validatedRecs.add(copy);
                        } else {
                            rejectedNotes.add("Rejected AI recommendation: " + String.join("; ", check.violations()));
                        }
                    }
                }
            }

            if (so.get("content_gaps") instanceof List<?> rawGaps) {
                rawGaps.forEach(g -> contentGaps.add(String.valueOf(g)));
            }
        }

        // Deterministic fallback if model unavailable or all findings rejected
        if (validatedFindings.isEmpty()) {
            executiveSummary = executiveSummary.isBlank()
                    ? "We reviewed " + collected.items().size() + " recent post(s) and highlighted the clearest patterns and practical ideas you can try next."
                    : executiveSummary;
            for (var issue : bundle.issues()) {
                Map<String, Object> df = new LinkedHashMap<>();
                df.put("finding_id", issue.findingCode());
                df.put("type", issue.status());
                df.put("explanation", issue.symptom());
                df.put("evidence_ids", issue.evidenceIds());
                df.put("confidence", issue.confidence());
                df.put("limitations", "Based on publicly visible stats only. Private watch-time and click-through insights stay inside YouTube Studio.");
                df.put("validation_status", issue.status());
                validatedFindings.add(df);
            }
        }

        if (validatedRecs.isEmpty()) {
            for (var issue : bundle.issues()) {
                Map<String, Object> dr = new LinkedHashMap<>();
                dr.put("problem_identified", issue.title());
                dr.put("evidence_ids", issue.evidenceIds());
                dr.put("possible_explanation", "Your topic choice, opening seconds, and posting timing often explain why some posts take off faster than others.");
                dr.put("action_to_test", "Try changing just one thing — like your opening hook or main topic — across your next few posts and compare results after two weeks.");
                dr.put("metric_to_monitor", "Views and engagement rate");
                dr.put("limitations", "No guaranteed growth outcome; repeat testing recommended.");
                validatedRecs.add(dr);
            }
        }

        // Persist research note snapshot cleanly separated from account metrics
        persistResearchNote(
                "CONTENT_PATTERN", collected.platformScope(),
                "Latest Investigation Summary (" + runId + ")",
                executiveSummary,
                null, false, collected.qualityReport().insufficientSample() ? "LOW" : "MEDIUM",
                "Validated against retrieved evidence ledger; external trends require explicit web/X search tools."
        );

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("investigation_id", runId);
        out.put("platform_scope", collected.platformScope());
        out.put("source_mode", collected.sourceMode());
        out.put("provider_used", llmRes.providerUsed());
        out.put("model_used", llmRes.modelUsed());
        out.put("model_status", llmRes.status());
        out.put("model_status_note", llmRes.statusNote());
        out.put("cache_hit", llmRes.cacheHit());
        out.put("input_tokens", llmRes.inputTokens());
        out.put("output_tokens", llmRes.outputTokens());
        out.put("estimated_cost_usd", llmRes.estimatedCostUsd());
        out.put("latency_ms", llmRes.latencyMs());
        out.put("executive_summary", executiveSummary);
        out.put("findings", validatedFindings);
        out.put("recommendations", validatedRecs);
        out.put("content_gaps", contentGaps);
        out.put("evidence", bundle.evidenceRecords().stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("evidence_id", e.getEvidenceCode());
            m.put("platform", e.getPlatform());
            m.put("metric", e.getMetric());
            m.put("value", e.getNumericValue() != null ? e.getNumericValue() : e.getTextValue());
            m.put("status", e.getStatus());
            m.put("source", e.getSource());
            m.put("sample_size", e.getSampleSize());
            m.put("period", e.getMeasurementPeriod());
            return m;
        }).toList());
        out.put("rejected_notes", rejectedNotes);
        out.put("generated_at", Instant.now().toString());
        return out;
    }

    public Map<String, Object> getResearchOverview() {
        List<ResearchNote> notes = researchNoteRepository.findTop50ByOrderByRetrievedAtDesc();
        var collected = collectionService.collect("ALL", null, false);
        var bundle = diagnosisService.diagnose(collected, "RESEARCH-SCAN");

        List<Map<String, Object>> anomalies = bundle.issues().stream()
                .filter(i -> "INCONSISTENT_PERFORMANCE".equals(i.problemCategory()) || "DATA_CONFLICT".equals(i.problemCategory()))
                .map(i -> Map.<String, Object>of(
                        "code", i.findingCode(),
                        "title", i.title(),
                        "symptom", i.symptom(),
                        "status", i.status(),
                        "evidence_ids", i.evidenceIds()
                ))
                .toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("notes", notes.stream().map(n -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("category", n.getCategory());
            m.put("platform", n.getPlatform());
            m.put("title", n.getTitle());
            m.put("summary", n.getSummary());
            m.put("source_url", n.getSourceUrl());
            m.put("published_date", n.getPublishedDate());
            m.put("retrieved_at", n.getRetrievedAt().toString());
            m.put("external_research", n.isExternalResearch());
            m.put("confidence", n.getConfidence());
            m.put("limitations", n.getLimitations());
            return m;
        }).toList());
        out.put("anomalies", anomalies);
        out.put("content_gaps_guidance", "Run an Investigation with your connected YouTube or X dataset to identify under-represented topic clusters.");
        out.put("separation_note", "External web/trend research entries are stored separately from verified customer account measurements.");
        out.put("allowed_tools", toolExecutor.allowedToolNames());
        return out;
    }

    private void persistResearchNote(
            String category, String platform, String title, String summary,
            String sourceUrl, boolean external, String confidence, String limitations
    ) {
        ResearchNote rn = new ResearchNote();
        rn.setId("RES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        rn.setCategory(category);
        rn.setPlatform(platform);
        rn.setTitle(title);
        rn.setSummary(summary);
        rn.setSourceUrl(sourceUrl);
        rn.setPublishedDate(null);
        rn.setRetrievedAt(Instant.now());
        rn.setExternalResearch(external);
        rn.setConfidence(confidence);
        rn.setLimitations(limitations);
        researchNoteRepository.save(rn);
    }

    private String mapFindingStatus(String reqType) {
        if ("VERIFIED_FACT".equalsIgnoreCase(reqType)) return InsightValidationService.STATUS_VERIFIED;
        if ("HYPOTHESIS".equalsIgnoreCase(reqType)) return InsightValidationService.STATUS_HYPOTHESIS;
        if ("INSUFFICIENT_DATA".equalsIgnoreCase(reqType)) return InsightValidationService.STATUS_INSUFFICIENT_DATA;
        return InsightValidationService.STATUS_OBSERVED_PATTERN;
    }
}
