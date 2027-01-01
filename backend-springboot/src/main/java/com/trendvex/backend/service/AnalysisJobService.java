package com.trendvex.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.dto.UrlDetectionResult;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.AnalysisJob;
import com.trendvex.backend.model.EvidenceRecord;
import com.trendvex.backend.model.PerformanceFinding;
import com.trendvex.backend.model.Recommendation;
import com.trendvex.backend.repository.AnalysisJobRepository;
import com.trendvex.backend.repository.EvidenceRepository;
import com.trendvex.backend.repository.FindingRepository;
import com.trendvex.backend.repository.RecommendationRepository;
import com.trendvex.backend.service.DataQualityService.DataQualityReport;
import com.trendvex.backend.service.MetricNormalizationService.NormalizedContentMetrics;
import com.trendvex.backend.service.PatternDetectionService.DistributionStats;
import com.trendvex.backend.service.PerformanceDiagnosisService.DiagnosedIssue;
import com.trendvex.backend.service.PerformanceDiagnosisService.DiagnosisBundle;
import com.trendvex.backend.service.RootCauseInvestigationService.InvestigatedFinding;
import com.trendvex.backend.service.SocialDataCollectionService.CollectedDataset;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class AnalysisJobService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisJobService.class);
    private static final int MAX_JOBS_PER_MINUTE = 15;
    private static final Set<String> TERMINAL_STATES = Set.of("COMPLETED", "PARTIALLY_COMPLETED", "FAILED");

    private final UrlDetectorService urlDetectorService;
    private final AnalysisService analysisService;
    private final MetricNormalizationService normalizationService;
    private final DataQualityService dataQualityService;
    private final PatternDetectionService patternDetectionService;
    private final PerformanceDiagnosisService diagnosisService;
    private final RootCauseInvestigationService rootCauseService;
    private final InsightValidationService validationService;
    private final RecommendationService recommendationService;
    private final GrokClientService grokClientService;
    private final FourModuleIntelligenceService fourModuleService;
    private final XContentIntelligenceService xContentIntelligenceService;
    private final AnalysisJobRepository jobRepository;
    private final EvidenceRepository evidenceRepository;
    private final FindingRepository findingRepository;
    private final RecommendationRepository recommendationRepository;
    private final ObjectMapper objectMapper;

    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Deque<Long>> rateLimitBuckets = new ConcurrentHashMap<>();

    public AnalysisJobService(
            UrlDetectorService urlDetectorService,
            AnalysisService analysisService,
            MetricNormalizationService normalizationService,
            DataQualityService dataQualityService,
            PatternDetectionService patternDetectionService,
            PerformanceDiagnosisService diagnosisService,
            RootCauseInvestigationService rootCauseService,
            InsightValidationService validationService,
            RecommendationService recommendationService,
            GrokClientService grokClientService,
            FourModuleIntelligenceService fourModuleService,
            XContentIntelligenceService xContentIntelligenceService,
            AnalysisJobRepository jobRepository,
            EvidenceRepository evidenceRepository,
            FindingRepository findingRepository,
            RecommendationRepository recommendationRepository,
            ObjectMapper objectMapper) {
        this.urlDetectorService = urlDetectorService;
        this.analysisService = analysisService;
        this.normalizationService = normalizationService;
        this.dataQualityService = dataQualityService;
        this.patternDetectionService = patternDetectionService;
        this.diagnosisService = diagnosisService;
        this.rootCauseService = rootCauseService;
        this.validationService = validationService;
        this.recommendationService = recommendationService;
        this.grokClientService = grokClientService;
        this.fourModuleService = fourModuleService;
        this.xContentIntelligenceService = xContentIntelligenceService;
        this.jobRepository = jobRepository;
        this.evidenceRepository = evidenceRepository;
        this.findingRepository = findingRepository;
        this.recommendationRepository = recommendationRepository;
        this.objectMapper = objectMapper;
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    public Map<String, Object> submitJob(String rawUrl, String clientKey) {
        return submitJob(rawUrl, clientKey, null);
    }

    public Map<String, Object> submitJob(String rawUrl, String clientKey, String ownerUserId) {
        enforceRateLimit(clientKey == null ? "default" : clientKey);

        UrlDetectionResult detection = urlDetectorService.detectUrl(rawUrl);
        if (!detection.isValid()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    detection.getError() != null ? detection.getError() : "Please submit a valid YouTube or X link.");
        }

        if ("instagram".equalsIgnoreCase(detection.getPlatform())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Instagram is currently not supported. Please paste a YouTube or X link.");
        }

        String jobId = "ANL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        String ownerToken = UUID.randomUUID().toString().replace("-", "");
        String platform = detection.getPlatform().toUpperCase(Locale.ROOT);
        Instant now = Instant.now();

        AnalysisJob job = new AnalysisJob();
        job.setId(jobId);
        job.setOwnerToken(ownerToken);
        job.setOwnerUserId(ownerUserId);
        job.setSubmittedUrl(rawUrl.trim());
        job.setNormalizedUrl(detection.getNormalizedUrl());
        job.setPlatform(platform);
        job.setContentType(detection.getContentType());
        job.setContentId(detection.getContentId());
        job.setStatus("QUEUED");
        job.setCurrentStage("QUEUED");
        job.setCompletedStagesJson("[]");
        job.setLatestMessage("Job queued for TRENDVEX investigation.");
        job.setStartedAt(now);
        job.setUpdatedAt(now);
        jobRepository.save(job);

        executor.submit(() -> executePipeline(jobId));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("analysisId", jobId);
        response.put("ownerToken", ownerToken);
        response.put("status", "QUEUED");
        response.put("platform", platform);
        response.put("contentType", detection.getContentType());
        response.put("normalizedUrl", detection.getNormalizedUrl());
        return response;
    }

    public Map<String, Object> getJobStatus(String jobId, String providedToken) {
        return getJobStatus(jobId, providedToken, null);
    }

    public Map<String, Object> getJobStatus(String jobId, String providedToken, String authenticatedUserId) {
        AnalysisJob job = findAuthorizedJob(jobId, providedToken, authenticatedUserId);
        return toJobResponse(job);
    }

    public SseEmitter streamJob(String jobId, String providedToken) {
        return streamJob(jobId, providedToken, null);
    }

    public SseEmitter streamJob(String jobId, String providedToken, String authenticatedUserId) {
        AnalysisJob job = findAuthorizedJob(jobId, providedToken, authenticatedUserId);
        SseEmitter emitter = new SseEmitter(120_000L);

        CopyOnWriteArrayList<SseEmitter> list = emitters.computeIfAbsent(jobId, k -> new CopyOnWriteArrayList<>());
        list.add(emitter);

        Runnable cleanup = () -> list.remove(emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(e -> cleanup.run());

        try {
            emitter.send(SseEmitter.event().name("stage").data(toJobResponse(job)));
            if (TERMINAL_STATES.contains(job.getStatus())) {
                emitter.complete();
            }
        } catch (Exception e) {
            cleanup.run();
        }
        return emitter;
    }

    private AnalysisJob findAuthorizedJob(String jobId, String providedToken, String authenticatedUserId) {
        AnalysisJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Analysis job not found."));
        // Per-user isolation: if the job belongs to a user, ONLY that user may access
        // it
        if (job.getOwnerUserId() != null && !job.getOwnerUserId().isBlank()) {
            if (authenticatedUserId == null || !job.getOwnerUserId().equals(authenticatedUserId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized to access this analysis job.");
            }
        }
        if (providedToken == null || providedToken.isBlank() || !job.getOwnerToken().equals(providedToken.trim())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized to access this analysis job.");
        }
        return job;
    }

    private void executePipeline(String jobId) {
        List<String> completed = new ArrayList<>();
        try {
            AnalysisJob job = jobRepository.findById(jobId).orElse(null);
            if (job == null)
                return;

            // Stage 1: VALIDATING_LINK
            advance(job, "VALIDATING_LINK", completed, "Validating URL structure and security boundaries.");
            UrlDetectionResult det = urlDetectorService.detectUrl(job.getSubmittedUrl());
            if (!det.isValid() || "instagram".equalsIgnoreCase(det.getPlatform())) {
                failJob(job, completed, det.getError() != null ? det.getError() : "Unsupported or invalid URL.");
                return;
            }
            completed.add("VALIDATING_LINK");

            // Stage 2: IDENTIFYING_PLATFORM
            advance(job, "IDENTIFYING_PLATFORM", completed,
                    "Identified " + det.getPlatform().toUpperCase(Locale.ROOT) + " " + det.getContentType()
                            + " source.");
            job.setPlatform(det.getPlatform().toUpperCase(Locale.ROOT));
            job.setContentType(det.getContentType());
            job.setContentId(det.getContentId());
            job.setNormalizedUrl(det.getNormalizedUrl());
            completed.add("IDENTIFYING_PLATFORM");

            // Stage 3: RETRIEVING_DATA
            advance(job, "RETRIEVING_DATA", completed,
                    "Contacting official " + det.getPlatform().toUpperCase(Locale.ROOT)
                            + " API for public/authorized data.");
            Map<String, Object> record = analysisService.analyzeUrl(job.getSubmittedUrl(), job.getOwnerUserId());
            String recordId = String.valueOf(record.get("id"));
            job.setAnalysisRecordId(recordId);
            String retrievalStatus = String.valueOf(record.getOrDefault("retrieval_status", "api_failure"));
            boolean isDemo = Boolean.TRUE.equals(record.get("is_demo"));
            boolean isLive = "live_success".equalsIgnoreCase(retrievalStatus);
            boolean partialRetrieval = !isLive && !isDemo;
            completed.add("RETRIEVING_DATA");

            // Stage 4: VALIDATING_DATA
            advance(job, "VALIDATING_DATA", completed,
                    "Checking metric completeness, denominators, and source freshness.");
            List<NormalizedContentMetrics> datasetItems = extractItemsForDiagnosis(record);
            DataQualityReport quality = dataQualityService.assess(datasetItems, Instant.now());
            completed.add("VALIDATING_DATA");

            // Stage 5: ANALYSING
            advance(job, "ANALYSING", completed,
                    "Computing medians, engagement rates, variance, and content comparisons.");
            List<Double> viewValues = datasetItems.stream()
                    .filter(i -> i.views() != null && i.views() > 0)
                    .map(i -> i.views().doubleValue())
                    .toList();
            List<Double> erValues = datasetItems.stream()
                    .filter(i -> i.engagementRate() != null)
                    .map(NormalizedContentMetrics::engagementRate)
                    .toList();
            DistributionStats viewStats = patternDetectionService.computeStats(viewValues);
            DistributionStats erStats = patternDetectionService.computeStats(erValues);
            completed.add("ANALYSING");

            // Stage 6: DIAGNOSING
            advance(job, "DIAGNOSING", completed,
                    "Evaluating evidence-linked symptoms and separating hypotheses from facts.");
            CollectedDataset collected = new CollectedDataset(
                    job.getPlatform(),
                    isDemo ? "SAMPLE_DEMO" : (isLive ? "LIVE_API" : "UNAVAILABLE"),
                    datasetItems,
                    quality,
                    Instant.now());
            DiagnosisBundle diag = diagnosisService.diagnose(collected, jobId);
            evidenceRepository.saveAll(diag.evidenceRecords());

            List<PerformanceFinding> savedFindings = new ArrayList<>();
            List<Map<String, Object>> findingDtos = new ArrayList<>();
            for (DiagnosedIssue issue : diag.issues()) {
                InvestigatedFinding inv = rootCauseService.investigate(issue);
                var v = validationService.validateFinding(
                        issue.symptom(), issue.evidenceIds(), diag.evidenceByCode(),
                        issue.status(), false, false);
                if (!v.valid() && !"INSUFFICIENT_DATA".equals(v.resolvedStatus()) &&
                        !"CONFLICTING_DATA".equals(v.resolvedStatus())) {
                    continue;
                }
                PerformanceFinding pf = new PerformanceFinding();
                pf.setId(UUID.randomUUID().toString());
                pf.setFindingCode(issue.findingCode());
                pf.setAnalysisRunId(jobId);
                pf.setPlatform(issue.platform());
                pf.setProblemCategory(issue.problemCategory());
                pf.setTitle(issue.title());
                pf.setSymptom(issue.symptom());
                pf.setStatus(v.resolvedStatus());
                pf.setConfidence(issue.confidence());
                pf.setEvidenceIdsJson(toJson(issue.evidenceIds()));
                pf.setPossibleExplanationsJson(toJson(inv.possibleExplanations()));
                pf.setMissingInformationJson(toJson(inv.missingInformation()));
                pf.setMeasurementPeriod(issue.measurementPeriod());
                pf.setTestable(issue.testable());
                pf.setCreatedAt(Instant.now());
                savedFindings.add(pf);

                Map<String, Object> fDto = new LinkedHashMap<>();
                fDto.put("id", pf.getId());
                fDto.put("findingCode", pf.getFindingCode());
                fDto.put("title", pf.getTitle());
                fDto.put("symptom", pf.getSymptom());
                fDto.put("status", pf.getStatus());
                fDto.put("confidence", pf.getConfidence());
                fDto.put("evidenceIds", issue.evidenceIds());
                fDto.put("possibleExplanations", inv.possibleExplanations());
                fDto.put("missingInformation", inv.missingInformation());
                fDto.put("problemCategory", pf.getProblemCategory());
                fDto.put("platform", pf.getPlatform());
                findingDtos.add(fDto);
            }
            findingRepository.saveAll(savedFindings);
            completed.add("DIAGNOSING");

            // Stage 7: GENERATING_INSIGHTS (Live AI reasoning constrained by evidence)
            advance(job, "GENERATING_INSIGHTS", completed,
                    "Running live AI intelligence reasoning over verified channel & content evidence.");
            var recResult = recommendationService.generateForFindings(jobId, savedFindings, diag.evidenceByCode());
            recommendationRepository.saveAll(recResult.recommendations());

            String aiSummary = "";
            String aiProvider = "DETERMINISTIC_FALLBACK";
            String aiModel = "local-evidence-engine";
            String aiStatus = "FALLBACK";
            long aiLatencyMs = 0L;
            int aiInputTokens = 0;
            int aiOutputTokens = 0;
            double aiCostUsd = 0.0;
            List<Map<String, Object>> aiRecommendations = new ArrayList<>();
            List<Map<String, Object>> aiRewrites = new ArrayList<>();

            try {
                boolean isOEmbedMode = "public_oembed".equalsIgnoreCase(retrievalStatus);
                Map<String, Object> aiContext = new LinkedHashMap<>();
                aiContext.put("platform", job.getPlatform());
                aiContext.put("content_type", job.getContentType());
                aiContext.put("retrieval_mode", retrievalStatus);
                aiContext.put("title", record.get("title"));
                aiContext.put("creator", record.get("creator"));
                aiContext.put("published_at", record.get("published_at"));
                aiContext.put("target_metrics", record.get("metrics"));
                aiContext.put("content_intelligence", record.get("content_intelligence"));
                aiContext.put("sample_size", datasetItems.size());
                aiContext.put("median_views", viewStats.median());
                aiContext.put("median_engagement_rate_pct", erStats.median());
                aiContext.put("sentiment", record.get("sentiment"));
                if (record.get("raw_data") instanceof Map<?, ?> rmRaw) {
                    aiContext.put("post_text", rmRaw.get("post_text"));
                    aiContext.put("hashtags", rmRaw.get("hashtags"));
                    aiContext.put("mentions", rmRaw.get("mentions"));
                    aiContext.put("has_media", rmRaw.get("has_media"));
                }
                aiContext.put("evidence", diag.evidenceRecords().stream().map(ev -> Map.of(
                        "evidence_id", ev.getEvidenceCode(),
                        "metric", ev.getMetric(),
                        "value", ev.getNumericValue() != null ? ev.getNumericValue() : "UNAVAILABLE",
                        "sample_size", ev.getSampleSize(),
                        "status", ev.getStatus())).toList());
                aiContext.put("content_items_sample", datasetItems.stream().limit(8).map(it -> Map.of(
                        "title", it.title(),
                        "views", it.views() != null ? it.views() : "UNAVAILABLE",
                        "engagement_rate", it.engagementRate() != null ? it.engagementRate() : "UNAVAILABLE"))
                        .toList());

                String sysPrompt = isOEmbedMode
                        ? """
                                You are TRENDVEX's friendly, accurate creative growth advisor speaking directly to a creator in plain, everyday English.
                                We retrieved the REAL X post text, author, date, hashtags, and mentions from X's public post feed — live view/like/reply/repost/follower counters are NOT available without X API v2 credits, and live web/X trend research is NOT active.
                                STRICT ACCURACY RULES:
                                - NEVER claim a hashtag or topic "is trending", "going viral", or "timely".
                                - NEVER claim the post has "high engagement", "low engagement", "flood of replies", or any fabricated view/like/reply/follower number.
                                - NEVER mention internal codes like EV-001, API names, or snake_case terms.
                                - Focus strictly on observable wording, hook clarity, mentions, hashtags, media presence, publication date, and CTA opportunities.
                                - Return strictly valid JSON with keys:
                                  "executive_summary" (2-3 crisp, honest sentences dissecting the actual wording, tags, mentions, and media cue — plus 1 short clause noting view/like counters aren't public yet),
                                  "rewrites" (array of 3 ready-to-post improved versions of THIS EXACT POST, each with keys: "label" (e.g. "Reply-Spark Version", "Punchy Hook Version", "Discovery Version"), "goal" (short 4-7 word benefit), "text" (natural, ready-to-copy X post text tailored to the exact subject/names in the post, max 270 chars, no fake stats)),
                                  "recommendations" (array of 3 objects with keys: "action" (max 10 words, identified opportunity), "whyTest" (1-2 factual sentences citing only observable wording/elements from the post), "howToImplement" (1-2 concrete edits for the next X post), "primaryMetric" (friendly metric to observe once tracking is enabled, e.g. "Replies & Reposts"), "evaluationWindow" (e.g. "7 days"), "limitations" (1 brief honest sentence about missing live counters), "evidenceIds" (string[] — backend-only reference from the provided list))
                                """
                        : """
                                You are TRENDVEX's friendly, accurate creative growth advisor speaking directly to a creator in plain, motivating, everyday human language.
                                Given real performance numbers for a YouTube video/channel or X post/profile, write insights that feel personal, clear, and genuinely helpful—NEVER robotic or technical.
                                Strict Rules:
                                - Never fabricate numbers, retention curves, thumbnail CTR, or demographics.
                                - NEVER claim a hashtag or topic "is trending" or "going viral" without external research data.
                                - NEVER mention internal codes like EV-001, EV-002, EV-006, API names, or technical field names like median_engagement_rate_pct anywhere in your text.
                                - Speak in clear, natural English (e.g., "Your usual video gets around 170K views" instead of "EV-001 median_views = 170063").
                                - Return strictly valid JSON with keys:
                                  "executive_summary" (2-3 crisp, warm sentences explaining how this content performed compared to the creator's typical uploads and the single biggest opportunity),
                                  "recommendations" (array of 3 objects with keys: "action" (punchy short title, max 10 words), "whyTest" (1-2 clear human sentences referencing real numbers, no EV codes), "howToImplement" (1-2 concrete steps the creator can do on their very next upload), "primaryMetric" (friendly name like "Views" or "Comments & Likes"), "evaluationWindow" (e.g. "2 weeks"), "limitations" (1 brief honest sentence), "evidenceIds" (string[] — backend-only reference from the provided list))
                                """;

                String userPrompt = "Investigate this verified dataset:\n" + objectMapper.writeValueAsString(aiContext);
                var llmRes = grokClientService.reasonWithEvidence(sysPrompt, userPrompt, Map.of(), false, false, 0.20);
                aiProvider = llmRes.providerUsed();
                aiModel = llmRes.modelUsed();
                aiStatus = llmRes.status();
                aiLatencyMs = llmRes.latencyMs();
                aiInputTokens = llmRes.inputTokens();
                aiOutputTokens = llmRes.outputTokens();
                aiCostUsd = llmRes.estimatedCostUsd();

                boolean hasPerfMetrics = !isOEmbedMode && (viewStats.sampleSize() > 0 || erStats.sampleSize() > 0);
                boolean hasExternalResearch = false;

                if (llmRes.liveSuccess() && llmRes.structuredOutput() != null) {
                    Object sumObj = llmRes.structuredOutput().get("executive_summary");
                    if (sumObj != null) {
                        String candidateSum = String.valueOf(sumObj);
                        var sumCheck = validationService.validateFinding(
                                candidateSum,
                                diag.evidenceRecords().isEmpty() ? List.of()
                                        : List.of(diag.evidenceRecords().get(0).getEvidenceCode()),
                                diag.evidenceByCode(),
                                InsightValidationService.STATUS_OBSERVED_PATTERN,
                                false,
                                false,
                                hasPerfMetrics,
                                hasExternalResearch);
                        if (sumCheck.valid()) {
                            aiSummary = candidateSum;
                        } else {
                            log.info("Filtered unsupported AI executive summary for {}: {}", jobId,
                                    sumCheck.violations());
                            aiSummary = isOEmbedMode
                                    ? "We loaded the real post text, author, date, and tags straight from X. Because live view, like, and reply counters aren't available without X API credits, this summary focuses strictly on your wording, mentions, hashtags, and call-to-action opportunities."
                                    : "";
                        }
                    }
                    if (llmRes.structuredOutput().get("rewrites") instanceof List<?> rawRewrites) {
                        for (Object rwo : rawRewrites) {
                            if (rwo instanceof Map<?, ?> rwm && rwm.get("text") != null) {
                                String rText = String.valueOf(rwm.get("text")).trim();
                                if (rText.length() >= 15 && rText.length() <= 320) {
                                    Map<String, Object> rw = new LinkedHashMap<>();
                                    rw.put("label", rwm.get("label") != null ? String.valueOf(rwm.get("label"))
                                            : "Improved Version");
                                    rw.put("goal", rwm.get("goal") != null ? String.valueOf(rwm.get("goal"))
                                            : "Stronger clarity & replies");
                                    rw.put("text", rText);
                                    aiRewrites.add(rw);
                                }
                            }
                        }
                    }
                    if (llmRes.structuredOutput().get("recommendations") instanceof List<?> rawRecs) {
                        for (Object rr : rawRecs) {
                            if (rr instanceof Map<?, ?> rm) {
                                String action = String.valueOf(rm.get("action"));
                                String whyTest = rm.get("whyTest") != null ? String.valueOf(rm.get("whyTest")) : "";
                                String howImpl = rm.get("howToImplement") != null
                                        ? String.valueOf(rm.get("howToImplement"))
                                        : "";
                                String limitations = rm.get("limitations") != null
                                        ? String.valueOf(rm.get("limitations"))
                                        : (isOEmbedMode
                                                ? "Based on observable wording and structure only; live X interaction counters aren't available without X API v2 credits."
                                                : "Based on publicly visible data only; results vary by topic and timing.");
                                List<String> evIds = rm.get("evidenceIds") instanceof List<?> el
                                        ? el.stream().map(String::valueOf).filter(diag.evidenceByCode()::containsKey)
                                                .toList()
                                        : List.of();
                                var recCheck = validationService.validateFinding(
                                        action + ". " + whyTest,
                                        evIds,
                                        diag.evidenceByCode(),
                                        InsightValidationService.STATUS_OBSERVED_PATTERN,
                                        true,
                                        false,
                                        hasPerfMetrics,
                                        hasExternalResearch);
                                if (action != null && recCheck.valid()) {
                                    Map<String, Object> rd = new LinkedHashMap<>();
                                    rd.put("id", "AI-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                                    rd.put("platform", job.getPlatform());
                                    rd.put("problemCategory", "AI_DEEP_INSIGHT");
                                    rd.put("action", action);
                                    rd.put("whyTest", whyTest);
                                    rd.put("howToImplement", howImpl);
                                    rd.put("identifiedOpportunity", action);
                                    rd.put("supportingObservation", whyTest);
                                    rd.put("proposedChange", howImpl);
                                    rd.put("expectedMetricToObserve",
                                            rm.get("primaryMetric") != null ? String.valueOf(rm.get("primaryMetric"))
                                                    : "Views");
                                    rd.put("limitations", limitations);
                                    rd.put("primaryMetric",
                                            rm.get("primaryMetric") != null ? String.valueOf(rm.get("primaryMetric"))
                                                    : "Views");
                                    rd.put("secondaryMetrics", "likes, replies");
                                    rd.put("evaluationWindow",
                                            rm.get("evaluationWindow") != null
                                                    ? String.valueOf(rm.get("evaluationWindow"))
                                                    : "2 weeks");
                                    rd.put("evidenceIds", evIds);
                                    rd.put("evidenceStrength", "AI_EVIDENCE_LINKED");
                                    rd.put("priorityScore", 92.0 - (aiRecommendations.size() * 4.0));
                                    rd.put("status", "PENDING");
                                    aiRecommendations.add(rd);
                                } else if (!recCheck.valid()) {
                                    log.info("Rejected unsupported AI recommendation for {}: {}", jobId,
                                            recCheck.violations());
                                }
                            }
                        }
                    }
                }
            } catch (Exception ex) {
                log.warn("Live AI enrichment fell back to deterministic analysis for {}: {}", jobId, ex.getMessage());
            }

            Map<String, Object> recRawForType = record.get("raw_data") instanceof Map<?, ?> r ? (Map<String, Object>) r
                    : Map.of();
            boolean isXPlatform = "X".equalsIgnoreCase(job.getPlatform());
            boolean isXPost = isXPlatform && "post".equalsIgnoreCase(job.getContentType());
            boolean isXProfile = isXPlatform && "profile".equalsIgnoreCase(job.getContentType());
            String retrievalMode = "public_oembed".equalsIgnoreCase(retrievalStatus) ? "PUBLIC_METADATA"
                    : (isDemo ? "DEMO_SAMPLE" : "LIVE_API");
            String analysisType = isXPost
                    ? XContentIntelligenceService.TYPE_POST_CONTENT_ANALYSIS
                    : (isXProfile ? XContentIntelligenceService.TYPE_PROFILE_IDENTIFICATION
                            : "CHANNEL_VIDEO_ANALYTICS");

            Map<String, Object> xContentAnalysis = null;
            if (isXPost) {
                String postTxt = recRawForType.get("post_text") != null
                        ? String.valueOf(recRawForType.get("post_text"))
                        : String.valueOf(record.getOrDefault("title", ""));
                List<String> htags = recRawForType.get("hashtags") instanceof List<?> hl
                        ? hl.stream().map(String::valueOf).toList()
                        : List.of();
                List<String> mnts = recRawForType.get("mentions") instanceof List<?> ml
                        ? ml.stream().map(String::valueOf).toList()
                        : List.of();
                boolean hasMed = Boolean.TRUE.equals(recRawForType.get("has_media"));
                xContentAnalysis = xContentIntelligenceService.analysePost(
                        postTxt,
                        String.valueOf(record.getOrDefault("creator", "X Creator")),
                        String.valueOf(record.getOrDefault("normalized_url", "")),
                        record.get("published_at") != null ? String.valueOf(record.get("published_at")) : null,
                        htags, mnts, hasMed, retrievalMode);
                if (!aiRewrites.isEmpty()) {
                    xContentAnalysis.put("suggestedRewrites", aiRewrites);
                }
            } else if (isXProfile) {
                xContentAnalysis = xContentIntelligenceService.buildProfileIdentification(
                        String.valueOf(record.getOrDefault("creator", "X Creator")),
                        String.valueOf(recRawForType.getOrDefault("handle", record.getOrDefault("content_id", ""))),
                        String.valueOf(record.getOrDefault("normalized_url", "")),
                        retrievalMode);
            }

            List<Map<String, Object>> recDtos = new ArrayList<>(aiRecommendations);
            if (isXPost && xContentAnalysis != null && aiRecommendations.isEmpty()) {
                recDtos.addAll(xContentIntelligenceService.buildGroundedPostRecommendations(xContentAnalysis,
                        job.getPlatform()));
            }
            for (Recommendation r : recResult.recommendations()) {
                // Skip generic "add more posts" fallback if we already generated specific X
                // post content recommendations
                if (isXPost && "INSUFFICIENT_SAMPLE".equals(r.getProblemCategory()) && !recDtos.isEmpty()) {
                    continue;
                }
                Map<String, Object> rd = new LinkedHashMap<>();
                rd.put("id", r.getId());
                rd.put("platform", r.getPlatform());
                rd.put("problemCategory", r.getProblemCategory());
                rd.put("action", r.getAction());
                rd.put("whyTest", r.getWhyTest());
                rd.put("howToImplement", r.getHowToImplement());
                rd.put("primaryMetric", r.getPrimaryMetric());
                rd.put("secondaryMetrics", r.getSecondaryMetrics());
                rd.put("evaluationWindow", r.getEvaluationWindow());
                rd.put("evidenceIds", parseStringList(r.getEvidenceIdsJson()));
                rd.put("evidenceStrength", r.getEvidenceStrength());
                rd.put("priorityScore", r.getPriorityScore());
                rd.put("status", r.getStatus());
                recDtos.add(rd);
            }
            // For X profile-only URLs, avoid emitting fabricated post-analysis
            // recommendations
            if (isXProfile && "PUBLIC_METADATA".equals(retrievalMode)) {
                recDtos = List.of();
                aiSummary = "We verified the public profile identity for "
                        + record.getOrDefault("creator", "this account")
                        + ". Recent posts and account numbers aren't available from a profile-only link — paste an individual X post URL for full content analysis.";
            }
            completed.add("GENERATING_INSIGHTS");

            // Stage 8: BUILDING_DASHBOARD
            advance(job, "BUILDING_DASHBOARD", completed,
                    "Assembling personalized TRENDVEX dashboard and report artifacts.");
            Map<String, Object> dashboardPayload = buildDashboardPayload(
                    record, datasetItems, viewStats, erStats, diag.evidenceRecords(),
                    findingDtos, recDtos, quality, isLive, isDemo, retrievalStatus);
            Map<String, Object> aiMeta = new LinkedHashMap<>();
            aiMeta.put("executiveSummary", aiSummary);
            aiMeta.put("provider", aiProvider);
            aiMeta.put("model", aiModel);
            aiMeta.put("status", aiStatus);
            aiMeta.put("latencyMs", aiLatencyMs);
            aiMeta.put("inputTokens", aiInputTokens);
            aiMeta.put("outputTokens", aiOutputTokens);
            aiMeta.put("estimatedCostUsd", aiCostUsd);
            dashboardPayload.put("aiIntelligence", aiMeta);
            @SuppressWarnings("unchecked")
            Map<String, Object> recMetricsMap = record.get("metrics") instanceof Map<?, ?> m ? (Map<String, Object>) m
                    : Map.of();
            @SuppressWarnings("unchecked")
            Map<String, Object> recRawMap = record.get("raw_data") instanceof Map<?, ?> r ? (Map<String, Object>) r
                    : Map.of();
            String textForQuality = recRawMap.get("post_text") != null
                    ? String.valueOf(recRawMap.get("post_text"))
                    : (record.get("title") != null ? String.valueOf(record.get("title")) : "");
            Map<String, Object> fourModules = fourModuleService.buildFourModules(
                    job.getPlatform(),
                    job.getContentType(),
                    retrievalStatus,
                    textForQuality,
                    record.get("published_at") != null ? String.valueOf(record.get("published_at")) : null,
                    recMetricsMap,
                    recRawMap,
                    false,
                    null,
                    "None active",
                    recDtos);
            dashboardPayload.put("fourModules", fourModules);
            dashboardPayload.put("retrievalMode", retrievalMode);
            dashboardPayload.put("analysisType", analysisType);
            if (xContentAnalysis != null) {
                dashboardPayload.put("contentAnalysis", xContentAnalysis);
            }
            boolean perfAvailable = isLive && (viewStats.sampleSize() > 0 || erStats.sampleSize() > 0);
            Map<String, Object> perfAvailability = new LinkedHashMap<>();
            perfAvailability.put("available", perfAvailable);
            perfAvailability.put("reason", perfAvailable
                    ? "Public metrics retrieved from platform API."
                    : "Additional authorized X API access required.");
            dashboardPayload.put("performanceMetrics", perfAvailability);
            if (isXPlatform && xContentAnalysis != null) {
                dashboardPayload.put("dataCoverage",
                        xContentIntelligenceService.buildDataCoverage(analysisType, xContentAnalysis, perfAvailable));
                dashboardPayload.put("limitations", List.of(
                        "Loaded real public post details from X.",
                        "Content-quality assessments evaluate text and metadata only — not visual media frames or measured audience response."));
            }
            completed.add("BUILDING_DASHBOARD");

            String finalStatus = partialRetrieval ? "PARTIALLY_COMPLETED" : "COMPLETED";
            job.setStatus(finalStatus);
            job.setCurrentStage("BUILDING_DASHBOARD");
            job.setCompletedStagesJson(toJson(completed));
            job.setLatestMessage("public_oembed".equalsIgnoreCase(retrievalStatus)
                    ? "Loaded your real X post text and crafted personalized growth tips."
                    : (partialRetrieval
                            ? "Analysis completed with limited data due to platform API permissions or access tier."
                            : "Your personalized TRENDVEX intelligence dashboard is ready."));
            job.setResultJson(toJson(dashboardPayload));
            job.setUpdatedAt(Instant.now());
            job.setCompletedAt(Instant.now());
            jobRepository.save(job);
            emitStage(job);

            log.info("Analysis job {} finished status={} platform={} items={}",
                    jobId, finalStatus, job.getPlatform(), datasetItems.size());
        } catch (Exception e) {
            log.error("Analysis job {} failed", jobId, e);
            jobRepository.findById(jobId).ifPresent(
                    j -> failJob(j, completed, "Unable to complete analysis right now. Please try again later."));
        }
    }

    @SuppressWarnings("unchecked")
    private List<NormalizedContentMetrics> extractItemsForDiagnosis(Map<String, Object> record) {
        List<NormalizedContentMetrics> out = new ArrayList<>();
        Object rawObj = record.get("raw_data");
        if (rawObj instanceof Map<?, ?> rawMap && rawMap.get("recent_videos") instanceof List<?> vids
                && !vids.isEmpty()) {
            String creator = String.valueOf(record.getOrDefault("creator", "YouTube Channel"));
            boolean isDemo = Boolean.TRUE.equals(record.get("is_demo"));
            for (Object itemObj : vids) {
                if (itemObj instanceof Map<?, ?> vMap) {
                    Map<String, Object> synthetic = new LinkedHashMap<>();
                    synthetic.put("content_id", vMap.get("content_id"));
                    synthetic.put("platform", "youtube");
                    synthetic.put("content_type", "video");
                    synthetic.put("title", vMap.get("title"));
                    synthetic.put("creator", creator);
                    synthetic.put("published_at", vMap.get("published_at"));
                    synthetic.put("is_demo", isDemo);
                    synthetic.put("retrieval_status", record.getOrDefault("retrieval_status", "live_success"));
                    synthetic.put("created_at", record.get("created_at"));
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("views", vMap.get("views"));
                    m.put("likes", vMap.get("likes"));
                    m.put("comments", vMap.get("comments"));
                    m.put("shares", vMap.get("shares"));
                    m.put("duration_seconds", vMap.get("duration_seconds"));
                    synthetic.put("metrics", m);
                    out.add(normalizationService.normalize(synthetic));
                }
            }
        }
        if (out.isEmpty()) {
            out.add(normalizationService.normalize(record));
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> buildDashboardPayload(
            Map<String, Object> record,
            List<NormalizedContentMetrics> items,
            DistributionStats viewStats,
            DistributionStats erStats,
            List<EvidenceRecord> evidence,
            List<Map<String, Object>> findings,
            List<Map<String, Object>> recs,
            DataQualityReport quality,
            boolean isLive,
            boolean isDemo,
            String retrievalStatus) {
        Map<String, Object> metrics = record.get("metrics") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
        Map<String, Object> raw = record.get("raw_data") instanceof Map<?, ?> r ? (Map<String, Object>) r : Map.of();
        Map<String, Object> transparency = record.get("transparency") instanceof Map<?, ?> t ? (Map<String, Object>) t
                : Map.of();

        // A. Profile overview
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("platform", String.valueOf(record.getOrDefault("platform", "")).toUpperCase(Locale.ROOT));
        profile.put("contentType", record.get("content_type"));
        profile.put("title", record.get("title"));
        profile.put("creator", record.get("creator"));
        profile.put("description", raw.get("post_text") != null ? raw.get("post_text") : null);
        profile.put("publishedAt", record.get("published_at"));
        profile.put("hashtags", raw.get("hashtags") instanceof List<?> hl ? hl : List.of());
        profile.put("mentions", raw.get("mentions") instanceof List<?> ml ? ml : List.of());
        profile.put("hasMedia", Boolean.TRUE.equals(raw.get("has_media")));
        profile.put("wordCount", metrics.get("word_count"));
        profile.put("thumbnailUrl", record.get("thumbnail_url"));
        profile.put("canonicalUrl", record.get("normalized_url"));
        profile.put("syncedAt", Instant.now().toString());
        profile.put("retrievalStatus", retrievalStatus);
        profile.put("isLive", isLive);
        profile.put("isDemo", isDemo);

        // B. Performance overview
        Long totalViews = toLong(metrics.get("views"));
        Long totalLikes = toLong(metrics.get("likes"));
        Long totalComments = toLong(metrics.get("comments"));
        Long totalShares = firstNonNull(toLong(metrics.get("shares")), toLong(metrics.get("reposts")));
        Long totalEng = (totalLikes != null || totalComments != null || totalShares != null)
                ? (totalLikes != null ? totalLikes : 0L) + (totalComments != null ? totalComments : 0L)
                        + (totalShares != null ? totalShares : 0L)
                : null;

        Map<String, Object> perf = new LinkedHashMap<>();
        perf.put("followersOrSubscribers",
                firstNonNull(toLong(metrics.get("followers")), toLong(metrics.get("subscribers"))));
        perf.put("following", metrics.get("following"));
        perf.put("postCount", metrics.get("post_count"));
        perf.put("views", totalViews);
        perf.put("impressions", firstNonNull(toLong(metrics.get("impressions")), totalViews));
        perf.put("likes", totalLikes);
        perf.put("comments", totalComments);
        perf.put("replies", firstNonNull(toLong(metrics.get("replies")), totalComments));
        perf.put("reposts", toLong(metrics.get("reposts")));
        perf.put("quotes", toLong(metrics.get("quotes")));
        perf.put("bookmarks", toLong(metrics.get("bookmarks")));
        perf.put("videoViews", toLong(metrics.get("video_views")));
        perf.put("sharesOrReposts", totalShares);
        perf.put("engagements", totalEng);
        perf.put("engagementRate", metrics.get("engagement_rate"));
        perf.put("engagementFormula", metrics.get("engagement_formula"));
        perf.put("contentCount", raw.get("recent_videos") instanceof List<?> rv && !rv.isEmpty() ? rv.size()
                : metrics.get("video_count"));
        perf.put("medianViews", viewStats.median());
        perf.put("medianEngagementRate", erStats.median());

        // C. Content intelligence (real recent videos when available, else the single
        // item)
        List<Map<String, Object>> contentList = new ArrayList<>();
        if (raw.get("recent_videos") instanceof List<?> rv && !rv.isEmpty()) {
            for (Object o : rv) {
                if (o instanceof Map<?, ?> vm) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    vm.forEach((k, v) -> row.put(String.valueOf(k), v));
                    contentList.add(row);
                }
            }
            contentList.sort(Comparator.comparingLong(
                    (Map<String, Object> r) -> r.get("views") instanceof Number n ? n.longValue() : -1L).reversed());
        } else {
            Map<String, Object> single = new LinkedHashMap<>();
            single.put("content_id", record.get("content_id"));
            single.put("title", record.get("title"));
            single.put("published_at", record.get("published_at"));
            single.put("thumbnail_url", record.get("thumbnail_url"));
            single.put("permalink", record.get("permalink"));
            single.put("views", metrics.get("views"));
            single.put("likes", metrics.get("likes"));
            single.put("comments", metrics.get("comments"));
            single.put("shares", totalShares);
            single.put("engagement_rate", metrics.get("engagement_rate"));
            contentList.add(single);
        }

        // Evidence DTOs
        List<Map<String, Object>> evDtos = new ArrayList<>();
        for (EvidenceRecord ev : evidence) {
            Map<String, Object> ed = new LinkedHashMap<>();
            ed.put("evidenceId", ev.getEvidenceCode());
            ed.put("platform", ev.getPlatform());
            ed.put("metric", ev.getMetric());
            ed.put("value", ev.getNumericValue() != null ? ev.getNumericValue() : ev.getTextValue());
            ed.put("source", ev.getSource());
            ed.put("sourceApiField", ev.getSourceApiField());
            ed.put("period", ev.getMeasurementPeriod());
            ed.put("sampleSize", ev.getSampleSize());
            ed.put("calculationMethod", ev.getCalculationMethod());
            ed.put("comparisonBaseline", ev.getComparisonBaseline());
            ed.put("confidenceLevel", ev.getConfidenceLevel());
            ed.put("status", ev.getStatus());
            ed.put("notes", ev.getNotes());
            evDtos.add(ed);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("analysisRecordId", record.get("id"));
        payload.put("profile", profile);
        payload.put("performance", perf);
        payload.put("contentItems", contentList);
        payload.put("contentIntelligence", record.get("content_intelligence"));
        payload.put("sentiment", record.get("sentiment"));
        payload.put("evidence", evDtos);
        payload.put("findings", findings);
        payload.put("recommendations", recs);
        payload.put("warnings", quality.warnings());
        payload.put("authorizationNote", transparency.get("authorization_status"));
        payload.put("pdfReportUrl", "/api/analyses/" + record.get("id") + "/report?format=pdf");
        payload.put("csvReportUrl", "/api/analyses/" + record.get("id") + "/report?format=csv");
        return payload;
    }

    private void advance(AnalysisJob job, String stage, List<String> completed, String message) {
        job.setStatus(stage);
        job.setCurrentStage(stage);
        job.setCompletedStagesJson(toJson(completed));
        job.setLatestMessage(message);
        job.setUpdatedAt(Instant.now());
        jobRepository.save(job);
        emitStage(job);
    }

    private void failJob(AnalysisJob job, List<String> completed, String reason) {
        job.setStatus("FAILED");
        job.setCurrentStage(job.getCurrentStage());
        job.setCompletedStagesJson(toJson(completed));
        job.setFailureReason(reason);
        job.setLatestMessage(reason);
        job.setUpdatedAt(Instant.now());
        job.setCompletedAt(Instant.now());
        jobRepository.save(job);
        emitStage(job);
    }

    private void emitStage(AnalysisJob job) {
        CopyOnWriteArrayList<SseEmitter> list = emitters.get(job.getId());
        if (list == null || list.isEmpty())
            return;
        Map<String, Object> payload = toJobResponse(job);
        for (SseEmitter em : list) {
            try {
                em.send(SseEmitter.event().name("stage").data(payload));
                if (TERMINAL_STATES.contains(job.getStatus())) {
                    em.complete();
                    list.remove(em);
                }
            } catch (Exception e) {
                list.remove(em);
            }
        }
    }

    private Map<String, Object> toJobResponse(AnalysisJob job) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("analysisId", job.getId());
        m.put("status", job.getStatus());
        m.put("platform", job.getPlatform());
        m.put("contentType", job.getContentType());
        m.put("normalizedUrl", job.getNormalizedUrl());
        m.put("currentStage", job.getCurrentStage());
        m.put("completedStages", parseStringList(job.getCompletedStagesJson()));
        m.put("latestMessage", job.getLatestMessage());
        m.put("failureReason", job.getFailureReason());
        m.put("analysisRecordId", job.getAnalysisRecordId());
        m.put("startedAt", job.getStartedAt() != null ? job.getStartedAt().toString() : null);
        m.put("updatedAt", job.getUpdatedAt() != null ? job.getUpdatedAt().toString() : null);
        m.put("completedAt", job.getCompletedAt() != null ? job.getCompletedAt().toString() : null);
        if (job.getResultJson() != null && !job.getResultJson().isBlank()) {
            try {
                m.put("result", objectMapper.readValue(job.getResultJson(), new TypeReference<Map<String, Object>>() {
                }));
            } catch (Exception ignored) {
            }
        }
        return m;
    }

    private void enforceRateLimit(String key) {
        long now = System.currentTimeMillis();
        long windowStart = now - 60_000L;
        Deque<Long> q = rateLimitBuckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst() < windowStart) {
                q.pollFirst();
            }
            if (q.size() >= MAX_JOBS_PER_MINUTE) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many analysis requests. Please wait a moment and try again.");
            }
            q.addLast(now);
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> parseStringList(String json) {
        if (json == null || json.isBlank())
            return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private Long toLong(Object val) {
        if (val instanceof Number n)
            return n.longValue();
        if (val instanceof String s && !s.isBlank()) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private Long firstNonNull(Long a, Long b) {
        return a != null ? a : b;
    }
}
