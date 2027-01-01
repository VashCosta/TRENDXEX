package com.trendvex.backend.service;

import com.trendvex.backend.service.MetricNormalizationService.NormalizedContentMetrics;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PatternDetectionService {

    public record DistributionStats(
            int sampleSize,
            Double median,
            Double min,
            Double max,
            Double iqr,
            Double spreadRatio // IQR / median for consistency check
    ) {}

    public DistributionStats computeStats(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return new DistributionStats(0, null, null, null, null, null);
        }
        List<Double> sorted = new ArrayList<>(values);
        Collections.sort(sorted);

        double med = percentile(sorted, 50);
        double q1 = percentile(sorted, 25);
        double q3 = percentile(sorted, 75);
        double iqr = Math.max(0.0, q3 - q1);
        Double spread = med > 0 ? round2(iqr / med) : null;

        return new DistributionStats(
                sorted.size(),
                round2(med),
                round2(sorted.get(0)),
                round2(sorted.get(sorted.size() - 1)),
                round2(iqr),
                spread
        );
    }

    public Map<String, Double> medianViewsByContentType(List<NormalizedContentMetrics> items) {
        Map<String, List<Double>> grouped = new HashMap<>();
        for (NormalizedContentMetrics item : items) {
            if (item.views() != null && item.views() > 0) {
                grouped.computeIfAbsent(item.contentType(), k -> new ArrayList<>()).add(item.views().doubleValue());
            }
        }
        Map<String, Double> result = new HashMap<>();
        grouped.forEach((k, v) -> {
            if (!v.isEmpty()) {
                result.put(k, computeStats(v).median());
            }
        });
        return result;
    }

    public NormalizedContentMetrics findTopByViews(List<NormalizedContentMetrics> items) {
        return items.stream()
                .filter(i -> i.views() != null && i.views() > 0)
                .max(Comparator.comparingLong(NormalizedContentMetrics::views))
                .orElse(null);
    }

    public NormalizedContentMetrics findLowestByEngagement(List<NormalizedContentMetrics> items) {
        return items.stream()
                .filter(i -> i.engagementRate() != null)
                .min(Comparator.comparingDouble(NormalizedContentMetrics::engagementRate))
                .orElse(null);
    }

    private double percentile(List<Double> sorted, double pct) {
        if (sorted.size() == 1) return sorted.get(0);
        double idx = (pct / 100.0) * (sorted.size() - 1);
        int lo = (int) Math.floor(idx);
        int hi = (int) Math.ceil(idx);
        double weight = idx - lo;
        return sorted.get(lo) * (1.0 - weight) + sorted.get(hi) * weight;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
