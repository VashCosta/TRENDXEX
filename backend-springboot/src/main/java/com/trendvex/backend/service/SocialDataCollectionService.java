package com.trendvex.backend.service;

import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.MetricSnapshot;
import com.trendvex.backend.repository.MetricSnapshotRepository;
import com.trendvex.backend.service.DataQualityService.DataQualityReport;
import com.trendvex.backend.service.MetricNormalizationService.NormalizedContentMetrics;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class SocialDataCollectionService {

    public record CollectedDataset(
            String platformScope,
            String sourceMode,
            List<NormalizedContentMetrics> items,
            DataQualityReport qualityReport,
            Instant collectedAt
    ) {}

    private final AnalysisService analysisService;
    private final MetricNormalizationService normalizationService;
    private final DataQualityService dataQualityService;
    private final MetricSnapshotRepository snapshotRepository;

    public SocialDataCollectionService(
            AnalysisService analysisService,
            MetricNormalizationService normalizationService,
            DataQualityService dataQualityService,
            MetricSnapshotRepository snapshotRepository
    ) {
        this.analysisService = analysisService;
        this.normalizationService = normalizationService;
        this.dataQualityService = dataQualityService;
        this.snapshotRepository = snapshotRepository;
    }

    public CollectedDataset collect(String platformFilter, String runId, boolean persistSnapshots) {
        String scope = platformFilter == null ? "ALL" : platformFilter.trim().toUpperCase(Locale.ROOT);
        if ("INSTAGRAM".equals(scope)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Instagram has been removed from active workflows. Use YOUTUBE, X, or ALL.");
        }

        List<Map<String, Object>> raw = analysisService.listAnalyses(100);
        List<NormalizedContentMetrics> normalized = new ArrayList<>();

        for (Map<String, Object> rec : raw) {
            String p = String.valueOf(rec.getOrDefault("platform", "")).toUpperCase(Locale.ROOT);
            if ("INSTAGRAM".equals(p)) continue;
            if (!"ALL".equals(scope) && !scope.equals(p)) continue;

            NormalizedContentMetrics n = normalizationService.normalize(rec);
            normalized.add(n);

            if (persistSnapshots && runId != null) {
                MetricSnapshot snap = new MetricSnapshot();
                snap.setId(UUID.randomUUID().toString());
                snap.setAnalysisRunId(runId);
                snap.setPlatform(n.platform());
                snap.setAccountId(n.creator());
                snap.setContentId(n.contentId());
                snap.setViews(n.views());
                snap.setLikes(n.likes());
                snap.setComments(n.comments());
                snap.setSharesOrReposts(n.sharesOrReposts());
                snap.setSubscribersOrFollowers(n.subscribersOrFollowers());
                snap.setEngagementRate(n.engagementRate());
                snap.setSource(n.source());
                snap.setDemo(n.demo());
                snap.setCapturedAt(Instant.now());
                snapshotRepository.save(snap);
            }
        }

        DataQualityReport quality = dataQualityService.assess(normalized, Instant.now());

        String sourceMode;
        if (normalized.isEmpty()) {
            sourceMode = "UNAVAILABLE";
        } else if (quality.liveRecordsCount() > 0 && quality.demoRecordsCount() == 0) {
            sourceMode = "LIVE_API";
        } else if (quality.liveRecordsCount() > 0 && quality.demoRecordsCount() > 0) {
            sourceMode = "MIXED";
        } else {
            sourceMode = "SAMPLE_DEMO";
        }

        return new CollectedDataset(scope, sourceMode, normalized, quality, Instant.now());
    }
}
