package com.trendvex.backend.service;

import com.trendvex.backend.dto.ExperimentRequest;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.EvidenceRecord;
import com.trendvex.backend.model.MetricSnapshot;
import com.trendvex.backend.repository.EvidenceRepository;
import com.trendvex.backend.repository.MetricSnapshotRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class GrokToolExecutorService {

    private final AnalysisService analysisService;
    private final MetricSnapshotRepository snapshotRepository;
    private final EvidenceRepository evidenceRepository;
    private final PatternDetectionService patternService;
    private final SocialDataCollectionService collectionService;
    private final ExperimentPlanningService experimentService;

    public GrokToolExecutorService(
            AnalysisService analysisService,
            MetricSnapshotRepository snapshotRepository,
            EvidenceRepository evidenceRepository,
            PatternDetectionService patternService,
            SocialDataCollectionService collectionService,
            ExperimentPlanningService experimentService
    ) {
        this.analysisService = analysisService;
        this.snapshotRepository = snapshotRepository;
        this.evidenceRepository = evidenceRepository;
        this.patternService = patternService;
        this.collectionService = collectionService;
        this.experimentService = experimentService;
    }

    public List<String> allowedToolNames() {
        return List.of(
                "getAccountMetrics",
                "getHistoricalMetrics",
                "getTopPerformingContent",
                "compareContentGroups",
                "searchRelevantTopics",
                "getEvidenceRecords",
                "createExperimentProposal"
        );
    }

    public Map<String, Object> executeTool(String toolName, Map<String, Object> args) {
        Map<String, Object> safeArgs = args == null ? Map.of() : args;
        return switch (toolName) {
            case "getAccountMetrics" -> getAccountMetrics(String.valueOf(safeArgs.getOrDefault("platform", "ALL")));
            case "getHistoricalMetrics" -> getHistoricalMetrics(String.valueOf(safeArgs.getOrDefault("platform", "YOUTUBE")));
            case "getTopPerformingContent" -> getTopPerformingContent(safeArgs);
            case "compareContentGroups" -> compareContentGroups(String.valueOf(safeArgs.getOrDefault("platform", "ALL")));
            case "searchRelevantTopics" -> searchRelevantTopics(safeArgs);
            case "getEvidenceRecords" -> getEvidenceRecords(safeArgs);
            case "createExperimentProposal" -> createExperimentProposal(safeArgs);
            default -> throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Tool '" + toolName + "' is not authorized. Allowed tools: " + allowedToolNames());
        };
    }

    private Map<String, Object> getAccountMetrics(String platform) {
        var collected = collectionService.collect(platform, null, false);
        long views = 0L;
        long likes = 0L;
        long comments = 0L;
        long subs = 0L;
        boolean hasViews = false;
        boolean hasSubs = false;
        for (var i : collected.items()) {
            if (i.views() != null) { views += i.views(); hasViews = true; }
            if (i.likes() != null) likes += i.likes();
            if (i.comments() != null) comments += i.comments();
            if (i.subscribersOrFollowers() != null) { subs += i.subscribersOrFollowers(); hasSubs = true; }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("platform_scope", collected.platformScope());
        out.put("source_mode", collected.sourceMode());
        out.put("record_count", collected.items().size());
        out.put("total_views", hasViews ? views : null);
        out.put("total_likes", likes);
        out.put("total_comments", comments);
        out.put("total_subscribers_or_followers", hasSubs ? subs : null);
        out.put("missing_views_count", collected.qualityReport().missingViewsCount());
        return out;
    }

    private Map<String, Object> getHistoricalMetrics(String platform) {
        String p = platform.trim().toUpperCase(Locale.ROOT);
        List<MetricSnapshot> snaps = snapshotRepository.findByPlatformOrderByCapturedAtDesc(p);
        return Map.of(
                "platform", p,
                "snapshot_count", snaps.size(),
                "snapshots", snaps.stream().limit(15).map(s -> Map.of(
                        "content_id", s.getContentId() != null ? s.getContentId() : "",
                        "views", s.getViews() != null ? s.getViews() : "UNAVAILABLE",
                        "engagement_rate", s.getEngagementRate() != null ? s.getEngagementRate() : "UNAVAILABLE",
                        "captured_at", s.getCapturedAt().toString(),
                        "is_demo", s.isDemo()
                )).toList()
        );
    }

    private Map<String, Object> getTopPerformingContent(Map<String, Object> args) {
        int limit = args.get("limit") instanceof Number n ? Math.min(10, Math.max(1, n.intValue())) : 5;
        String plat = String.valueOf(args.getOrDefault("platform", "ALL"));
        var collected = collectionService.collect(plat, null, false);
        var top = collected.items().stream()
                .sorted(Comparator.comparingLong(
                        (MetricNormalizationService.NormalizedContentMetrics i) -> i.views() != null ? i.views() : -1L
                ).reversed())
                .limit(limit)
                .map(i -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("content_id", i.contentId());
                    m.put("platform", i.platform());
                    m.put("title", i.title());
                    m.put("views", i.views());
                    m.put("engagement_rate", i.engagementRate());
                    m.put("source", i.source());
                    m.put("is_demo", i.demo());
                    return m;
                })
                .toList();
        return Map.of("count", top.size(), "items", top);
    }

    private Map<String, Object> compareContentGroups(String platform) {
        var collected = collectionService.collect(platform, null, false);
        Map<String, Double> medians = patternService.medianViewsByContentType(collected.items());
        return Map.of(
                "platform_scope", collected.platformScope(),
                "sample_size", collected.items().size(),
                "median_views_by_content_type", medians
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> searchRelevantTopics(Map<String, Object> args) {
        String query = String.valueOf(args.getOrDefault("query", "")).trim().toLowerCase(Locale.ROOT);
        List<Map<String, Object>> records = analysisService.listAnalyses(30);
        Map<String, Integer> topicCounts = new LinkedHashMap<>();
        for (Map<String, Object> rec : records) {
            if (rec.get("content_intelligence") instanceof Map<?, ?> ci
                    && ci.get("topics") instanceof List<?> topics) {
                for (Object t : topics) {
                    String s = String.valueOf(t);
                    if (query.isEmpty() || s.toLowerCase(Locale.ROOT).contains(query)) {
                        topicCounts.merge(s, 1, Integer::sum);
                    }
                }
            }
        }
        return Map.of("query", query, "matched_topics", topicCounts);
    }

    private Map<String, Object> getEvidenceRecords(Map<String, Object> args) {
        String runId = args.get("runId") != null ? String.valueOf(args.get("runId")) : "";
        List<EvidenceRecord> list = !runId.isBlank()
                ? evidenceRepository.findByAnalysisRunIdOrderByEvidenceCodeAsc(runId)
                : evidenceRepository.findTop100ByOrderByRetrievedAtDesc();
        return Map.of(
                "count", list.size(),
                "evidence", list.stream().limit(25).map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("evidence_id", e.getEvidenceCode());
                    m.put("platform", e.getPlatform());
                    m.put("metric", e.getMetric());
                    m.put("value", e.getNumericValue() != null ? e.getNumericValue() : e.getTextValue());
                    m.put("status", e.getStatus());
                    m.put("sample_size", e.getSampleSize());
                    m.put("source", e.getSource());
                    return m;
                }).toList()
        );
    }

    private Map<String, Object> createExperimentProposal(Map<String, Object> args) {
        ExperimentRequest req = new ExperimentRequest();
        req.setPlatform(String.valueOf(args.getOrDefault("platform", "YOUTUBE")));
        req.setProblem(String.valueOf(args.getOrDefault("problem", "Performance variance observed in sample")));
        req.setHypothesis(String.valueOf(args.getOrDefault("hypothesis", "Testing a structured opening may improve engagement.")));
        req.setProposedAction(String.valueOf(args.getOrDefault("proposed_action", "Publish 2 matched test posts with clear opening hooks.")));
        req.setBaselineMetric(String.valueOf(args.getOrDefault("baseline_metric", "views")));
        req.setPrimarySuccessMetric(String.valueOf(args.getOrDefault("primary_success_metric", "views")));
        if (args.get("baseline_value") instanceof Number n) {
            req.setBaselineValue(n.doubleValue());
        }
        req.setMeasurementWindowDays(14);
        var created = experimentService.createExperiment(req);
        return Map.of("experiment_id", created.getId(), "status", created.getStatus(), "platform", created.getPlatform());
    }
}
