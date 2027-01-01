package com.trendvex.backend.service;

import com.trendvex.backend.model.EvidenceRecord;
import com.trendvex.backend.service.MetricNormalizationService.NormalizedContentMetrics;
import com.trendvex.backend.service.PatternDetectionService.DistributionStats;
import com.trendvex.backend.service.SocialDataCollectionService.CollectedDataset;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PerformanceDiagnosisService {

    public record DiagnosedIssue(
            String findingCode,
            String platform,
            String problemCategory,
            String title,
            String symptom,
            String status,
            String confidence,
            List<String> evidenceIds,
            String measurementPeriod,
            boolean testable
    ) {}

    public record DiagnosisBundle(
            List<EvidenceRecord> evidenceRecords,
            Map<String, EvidenceRecord> evidenceByCode,
            List<DiagnosedIssue> issues,
            DistributionStats viewStats,
            DistributionStats engagementStats,
            Map<String, Double> medianByContentType
    ) {}

    private final PatternDetectionService patternDetectionService;

    public PerformanceDiagnosisService(PatternDetectionService patternDetectionService) {
        this.patternDetectionService = patternDetectionService;
    }

    public DiagnosisBundle diagnose(CollectedDataset dataset, String runId) {
        List<NormalizedContentMetrics> items = dataset.items();
        List<EvidenceRecord> evidenceList = new ArrayList<>();
        Map<String, EvidenceRecord> evidenceMap = new LinkedHashMap<>();
        List<DiagnosedIssue> issues = new ArrayList<>();
        int evCounter = 1;
        int fndCounter = 1;

        String period = "AVAILABLE_HISTORY";
        String platformLabel = dataset.platformScope();

        List<Double> viewValues = items.stream()
                .filter(i -> i.views() != null && i.views() > 0)
                .map(i -> i.views().doubleValue())
                .toList();
        List<Double> erValues = items.stream()
                .filter(i -> i.engagementRate() != null)
                .map(NormalizedContentMetrics::engagementRate)
                .toList();

        DistributionStats viewStats = patternDetectionService.computeStats(viewValues);
        DistributionStats erStats = patternDetectionService.computeStats(erValues);
        Map<String, Double> byType = patternDetectionService.medianViewsByContentType(items);

        boolean allDemo = dataset.qualityReport().demoRecordsCount() > 0 && dataset.qualityReport().liveRecordsCount() == 0;
        String primarySource = allDemo ? "SAMPLE_DATASET" : ("YOUTUBE".equals(platformLabel) ? "YOUTUBE_DATA_API" : ("X".equals(platformLabel) ? "X_API_V2" : "PLATFORM_APIS"));

        // EV-001: Median Views
        EvidenceRecord evMedianViews = createEvidence(
                String.format("EV-%03d", evCounter++), runId, platformLabel,
                "median_views", viewStats.median(),
                viewStats.median() == null ? "UNAVAILABLE" : "public_metrics.views",
                primarySource, period, viewStats.sampleSize(),
                "Statistical median of disclosed positive view counts across available sample",
                "Distribution IQR: " + (viewStats.iqr() != null ? viewStats.iqr() : "N/A"),
                viewStats.sampleSize() >= 3 ? "HIGH" : (viewStats.sampleSize() > 0 ? "LOW" : "NONE"),
                viewStats.median() == null ? InsightValidationService.STATUS_UNAVAILABLE
                        : (viewStats.sampleSize() >= 3 ? InsightValidationService.STATUS_VERIFIED : InsightValidationService.STATUS_INSUFFICIENT_DATA),
                allDemo,
                viewStats.median() == null ? "No positive view counts available." : "Computed from " + viewStats.sampleSize() + " records."
        );
        addEvidence(evidenceList, evidenceMap, evMedianViews);

        // EV-002: Median Engagement Rate
        EvidenceRecord evMedianEr = createEvidence(
                String.format("EV-%03d", evCounter++), runId, platformLabel,
                "median_engagement_rate_pct", erStats.median(),
                erStats.median() == null ? "UNAVAILABLE" : "computed(likes,comments,shares/views)",
                primarySource, period, erStats.sampleSize(),
                "Median of (likes + comments + shares/reposts) / views * 100 across valid denominators",
                "Range: " + (erStats.min() != null ? erStats.min() + "% - " + erStats.max() + "%" : "N/A"),
                erStats.sampleSize() >= 3 ? "HIGH" : (erStats.sampleSize() > 0 ? "LOW" : "NONE"),
                erStats.median() == null ? InsightValidationService.STATUS_UNAVAILABLE
                        : (erStats.sampleSize() >= 3 ? InsightValidationService.STATUS_VERIFIED : InsightValidationService.STATUS_INSUFFICIENT_DATA),
                allDemo,
                erStats.median() == null ? "Denominator or interaction counts unavailable." : "Zero-view items excluded from rate calculation."
        );
        addEvidence(evidenceList, evidenceMap, evMedianEr);

        // EV-003: Data Quality / Sample Coverage
        EvidenceRecord evSample = createEvidence(
                String.format("EV-%03d", evCounter++), runId, platformLabel,
                "valid_record_count", (double) dataset.qualityReport().validMetricRecords(),
                "internal_quality_audit",
                "TRENDVEX_DATA_QUALITY", period, dataset.qualityReport().totalRecords(),
                "Count of records containing positive view/impression denominators",
                "Minimum pattern threshold: " + DataQualityService.MIN_SAMPLE_FOR_PATTERN,
                dataset.qualityReport().insufficientSample() ? "LOW" : "HIGH",
                dataset.qualityReport().conflictingRecordsCount() > 0 ? InsightValidationService.STATUS_CONFLICTING_DATA
                        : (dataset.qualityReport().insufficientSample() ? InsightValidationService.STATUS_INSUFFICIENT_DATA : InsightValidationService.STATUS_VERIFIED),
                allDemo,
                String.join(" | ", dataset.qualityReport().warnings())
        );
        addEvidence(evidenceList, evidenceMap, evSample);

        // Diagnose conflicting API results explicitly
        if (dataset.qualityReport().conflictingRecordsCount() > 0) {
            issues.add(new DiagnosedIssue(
                    String.format("FND-%03d", fndCounter++),
                    platformLabel,
                    "DATA_CONFLICT",
                    "Some recent numbers look inconsistent",
                    "A few of your recent snapshots changed sharply (" + dataset.qualityReport().conflictingRecordsCount() + " update(s) shifted by over 25% in the last hour). Double-check after the platform finishes updating.",
                    InsightValidationService.STATUS_CONFLICTING_DATA,
                    "HIGH",
                    List.of(evSample.getEvidenceCode()),
                    period,
                    false
            ));
        }

        // Diagnose insufficient data explicitly
        if (dataset.qualityReport().insufficientSample()) {
            issues.add(new DiagnosedIssue(
                    String.format("FND-%03d", fndCounter++),
                    platformLabel,
                    "INSUFFICIENT_SAMPLE",
                    "A few more posts will unlock deeper trends",
                    "We currently have " + dataset.qualityReport().validMetricRecords() + " post(s) with public views to compare. Adding at least " +
                            DataQualityService.MIN_SAMPLE_FOR_PATTERN + " recent posts lets us spot reliable patterns.",
                    InsightValidationService.STATUS_INSUFFICIENT_DATA,
                    "LOW",
                    List.of(evSample.getEvidenceCode()),
                    period,
                    true
            ));
        }

        // Diagnose inconsistent performance (IQR / median > 0.6)
        if (viewStats.sampleSize() >= 2 && viewStats.spreadRatio() != null && viewStats.spreadRatio() >= 0.5) {
            EvidenceRecord evSpread = createEvidence(
                    String.format("EV-%03d", evCounter++), runId, platformLabel,
                    "views_spread_ratio_iqr_over_median", viewStats.spreadRatio(),
                    "derived_distribution_stats", primarySource, period, viewStats.sampleSize(),
                    "IQR (" + viewStats.iqr() + ") / Median (" + viewStats.median() + ")",
                    "Stability target: < 0.50",
                    viewStats.sampleSize() >= 3 ? "MEDIUM" : "LOW",
                    viewStats.sampleSize() >= 3 ? InsightValidationService.STATUS_OBSERVED_PATTERN : InsightValidationService.STATUS_INSUFFICIENT_DATA,
                    allDemo,
                    "Wide dispersion indicates high content-to-content variance."
            );
            addEvidence(evidenceList, evidenceMap, evSpread);

            issues.add(new DiagnosedIssue(
                    String.format("FND-%03d", fndCounter++),
                    platformLabel,
                    "INCONSISTENT_PERFORMANCE",
                    "Your views swing widely from video to video",
                    "Your recent posts range from " + formatNum(viewStats.min()) + " to " + formatNum(viewStats.max()) +
                            " views, while a typical post lands around " + formatNum(viewStats.median()) + ". That means some topics are connecting much better than others.",
                    evSpread.getStatus(),
                    evSpread.getConfidenceLevel(),
                    List.of(evMedianViews.getEvidenceCode(), evSpread.getEvidenceCode()),
                    period,
                    true
            ));
        }

        // Diagnose top-performing content vs median
        NormalizedContentMetrics top = patternDetectionService.findTopByViews(items);
        if (top != null && viewStats.median() != null && viewStats.sampleSize() >= 2) {
            double ratio = Math.round((top.views() / viewStats.median()) * 100.0) / 100.0;
            EvidenceRecord evTop = createEvidence(
                    String.format("EV-%03d", evCounter++), runId, top.platform(),
                    "top_content_views", top.views().doubleValue(),
                    "public_metrics.views", top.source(), period, 1,
                    "Direct retrieval of highest disclosed view count in current sample",
                    "Median baseline: " + formatNum(viewStats.median()) + " (" + ratio + "x)",
                    "HIGH",
                    InsightValidationService.STATUS_OBSERVED_PATTERN,
                    top.demo(),
                    "Content: " + top.title()
            );
            addEvidence(evidenceList, evidenceMap, evTop);

            issues.add(new DiagnosedIssue(
                    String.format("FND-%03d", fndCounter++),
                    top.platform(),
                    "TOP_PERFORMER_IDENTIFIED",
                    "You have a standout hit leading the pack",
                    "'" + top.title() + "' hit " + formatNum(top.views().doubleValue()) + " views — roughly " + ratio + "x higher than a typical post on your channel (" + formatNum(viewStats.median()) + ").",
                    InsightValidationService.STATUS_OBSERVED_PATTERN,
                    viewStats.sampleSize() >= 3 ? "HIGH" : "MEDIUM",
                    List.of(evTop.getEvidenceCode(), evMedianViews.getEvidenceCode()),
                    period,
                    true
            ));
        }

        // Diagnose low engagement relative to platform sample
        NormalizedContentMetrics lowestEr = patternDetectionService.findLowestByEngagement(items);
        if (lowestEr != null && erStats.median() != null && erStats.sampleSize() >= 2 &&
                lowestEr.engagementRate() < erStats.median()) {
            EvidenceRecord evLow = createEvidence(
                    String.format("EV-%03d", evCounter++), runId, lowestEr.platform(),
                    "lowest_engagement_rate_pct", lowestEr.engagementRate(),
                    "computed(likes,comments,shares/views)", lowestEr.source(), period, 1,
                    lowestEr.engagementFormula(),
                    "Sample median ER: " + erStats.median() + "%",
                    "MEDIUM",
                    InsightValidationService.STATUS_OBSERVED_PATTERN,
                    lowestEr.demo(),
                    "Content: " + lowestEr.title()
            );
            addEvidence(evidenceList, evidenceMap, evLow);

            issues.add(new DiagnosedIssue(
                    String.format("FND-%03d", fndCounter++),
                    lowestEr.platform(),
                    "LOW_ENGAGEMENT",
                    "One post is getting fewer reactions than usual",
                    "'" + lowestEr.title() + "' earned a " + lowestEr.engagementRate() + "% engagement rate, compared to your usual " + erStats.median() + "%. Viewers watched it, so a clearer question or call-to-action could help spark more replies.",
                    InsightValidationService.STATUS_OBSERVED_PATTERN,
                    erStats.sampleSize() >= 3 ? "MEDIUM" : "LOW",
                    List.of(evLow.getEvidenceCode(), evMedianEr.getEvidenceCode()),
                    period,
                    true
            ));
        }

        // Explicit unavailable private analytics notice for YouTube
        if ("ALL".equals(platformLabel) || "YOUTUBE".equals(platformLabel)) {
            EvidenceRecord evPrivateYt = createEvidence(
                    String.format("EV-%03d", evCounter++), runId, "YOUTUBE",
                    "retention_and_thumbnail_ctr", null,
                    "youtube_analytics_oauth_required", "YOUTUBE_ANALYTICS_API", "UNAVAILABLE", 0,
                    "Requires owner-authorized YouTube Analytics OAuth",
                    "Not exposed by public YouTube Data API v3",
                    "NONE",
                    InsightValidationService.STATUS_UNAVAILABLE,
                    false,
                    "Private retention, impressions, CTR, and demographics are not available with a public API key."
            );
            addEvidence(evidenceList, evidenceMap, evPrivateYt);
        }

        return new DiagnosisBundle(evidenceList, evidenceMap, issues, viewStats, erStats, byType);
    }

    private void addEvidence(List<EvidenceRecord> list, Map<String, EvidenceRecord> map, EvidenceRecord ev) {
        list.add(ev);
        map.put(ev.getEvidenceCode(), ev);
    }

    private EvidenceRecord createEvidence(
            String code, String runId, String platform, String metric, Double value,
            String sourceField, String source, String period, int sampleSize,
            String method, String baseline, String confidence, String status, boolean demo, String notes
    ) {
        EvidenceRecord ev = new EvidenceRecord();
        ev.setId(UUID.randomUUID().toString());
        ev.setEvidenceCode(code);
        ev.setAnalysisRunId(runId);
        ev.setPlatform(platform);
        ev.setMetric(metric);
        ev.setNumericValue(value);
        ev.setTextValue(value == null ? "UNAVAILABLE" : null);
        ev.setSourceApiField(sourceField);
        ev.setSource(source);
        ev.setRetrievedAt(Instant.now());
        ev.setMeasurementPeriod(period);
        ev.setSampleSize(sampleSize);
        ev.setCalculationMethod(method);
        ev.setComparisonBaseline(baseline);
        ev.setConfidenceLevel(confidence);
        ev.setStatus(status);
        ev.setDemo(demo);
        ev.setNotes(notes);
        return ev;
    }

    private String formatNum(Double d) {
        if (d == null) return "Unavailable";
        return String.format("%,.0f", d);
    }
}
