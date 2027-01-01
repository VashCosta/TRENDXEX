package com.trendvex.backend.service;

import com.trendvex.backend.service.MetricNormalizationService.NormalizedContentMetrics;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DataQualityService {

    public static final int DEFAULT_STALE_DAYS = 7;
    public static final int MIN_SAMPLE_FOR_PATTERN = 3;

    public record DataQualityReport(
            int totalRecords,
            int validMetricRecords,
            int missingViewsCount,
            int zeroViewsCount,
            int staleRecordsCount,
            int conflictingRecordsCount,
            int demoRecordsCount,
            int liveRecordsCount,
            boolean insufficientSample,
            List<String> warnings
    ) {}

    public DataQualityReport assess(List<NormalizedContentMetrics> items, Instant referenceNow) {
        int missingViews = 0;
        int zeroViews = 0;
        int staleCount = 0;
        int demoCount = 0;
        int liveCount = 0;
        int validMetrics = 0;
        List<String> warnings = new ArrayList<>();

        Map<String, List<NormalizedContentMetrics>> byContentId = new HashMap<>();

        for (NormalizedContentMetrics item : items) {
            if (item.demo()) {
                demoCount++;
            } else if ("live_success".equalsIgnoreCase(item.retrievalStatus())) {
                liveCount++;
            }

            if (item.views() == null) {
                missingViews++;
            } else if (item.views() == 0L) {
                zeroViews++;
                warnings.add("Content '" + item.title() + "' has 0 views; engagement rate omitted to avoid division by zero.");
            } else {
                validMetrics++;
            }

            if (item.retrievedAt() != null &&
                    Duration.between(item.retrievedAt(), referenceNow).toDays() > DEFAULT_STALE_DAYS) {
                staleCount++;
            }

            if (item.contentId() != null && !item.contentId().equals("unknown")) {
                byContentId.computeIfAbsent(item.platform() + ":" + item.contentId(), k -> new ArrayList<>()).add(item);
            }
        }

        int conflicts = 0;
        for (Map.Entry<String, List<NormalizedContentMetrics>> entry : byContentId.entrySet()) {
            List<NormalizedContentMetrics> group = entry.getValue();
            if (group.size() < 2) continue;
            // Detect conflicting values retrieved within 1 hour for the same item
            for (int i = 0; i < group.size(); i++) {
                for (int j = i + 1; j < group.size(); j++) {
                    NormalizedContentMetrics a = group.get(i);
                    NormalizedContentMetrics b = group.get(j);
                    long minutesApart = Math.abs(Duration.between(a.retrievedAt(), b.retrievedAt()).toMinutes());
                    if (minutesApart <= 60 && a.views() != null && b.views() != null) {
                        long maxV = Math.max(a.views(), b.views());
                        long diff = Math.abs(a.views() - b.views());
                        if (maxV > 0 && (diff / (double) maxV) > 0.25) {
                            conflicts++;
                            warnings.add("Conflicting view counts detected for " + entry.getKey() +
                                    " (" + a.views() + " vs " + b.views() + " within " + minutesApart + "m).");
                        }
                    }
                }
            }
        }

        if (missingViews > 0) {
            warnings.add(missingViews + " record(s) are missing view/impression counts; metrics marked UNAVAILABLE.");
        }
        if (staleCount > 0) {
            warnings.add(staleCount + " record(s) are older than " + DEFAULT_STALE_DAYS + " days and may be stale.");
        }
        boolean insufficient = validMetrics < MIN_SAMPLE_FOR_PATTERN;
        if (insufficient) {
            warnings.add("Sample size (" + validMetrics + " valid record(s)) is below minimum threshold (" +
                    MIN_SAMPLE_FOR_PATTERN + ") for statistically meaningful pattern detection.");
        }

        return new DataQualityReport(
                items.size(),
                validMetrics,
                missingViews,
                zeroViews,
                staleCount,
                conflicts,
                demoCount,
                liveCount,
                insufficient,
                warnings
        );
    }
}
