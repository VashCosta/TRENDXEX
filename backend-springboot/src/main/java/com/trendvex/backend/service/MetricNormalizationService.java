package com.trendvex.backend.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class MetricNormalizationService {

    public record NormalizedContentMetrics(
            String contentId,
            String platform,
            String contentType,
            String title,
            String creator,
            String publishedAt,
            Instant retrievedAt,
            String source,
            boolean demo,
            Long views,
            Long likes,
            Long comments,
            Long sharesOrReposts,
            Long subscribersOrFollowers,
            Integer durationSeconds,
            Double engagementRate,
            String engagementFormula,
            String retrievalStatus,
            boolean hasZeroViews,
            boolean hasInvalidDenominator
    ) {}

    public Double calculateEngagementRate(Long views, Long likes, Long comments, Long sharesOrReposts) {
        if (views == null || views <= 0) {
            return null;
        }
        long l = likes != null && likes >= 0 ? likes : 0L;
        long c = comments != null && comments >= 0 ? comments : 0L;
        long s = sharesOrReposts != null && sharesOrReposts >= 0 ? sharesOrReposts : 0L;
        if (likes == null && comments == null && sharesOrReposts == null) {
            return null;
        }
        double rate = ((l + c + s) / (double) views) * 100.0;
        return Math.round(rate * 100.0) / 100.0;
    }

    public NormalizedContentMetrics normalize(Map<String, Object> record) {
        String platform = String.valueOf(record.getOrDefault("platform", "")).trim().toUpperCase(Locale.ROOT);
        Map<String, Object> m = asMap(record.get("metrics"));
        Map<String, Object> transparency = asMap(record.get("transparency"));

        Long views = toLong(m.get("views"));
        Long likes = toLong(m.get("likes"));
        Long comments = toLong(m.get("comments"));
        Long sharesOrReposts = "X".equals(platform)
                ? firstNonNull(toLong(m.get("reposts")), toLong(m.get("shares")))
                : toLong(m.get("shares"));
        Long followers = firstNonNull(toLong(m.get("subscribers")), toLong(m.get("followers_or_subscribers")));
        Integer duration = toInt(m.get("duration_seconds"));

        boolean zeroViews = views != null && views == 0L;
        boolean invalidDenom = views == null || views <= 0L;
        Double calculatedRate = calculateEngagementRate(views, likes, comments, sharesOrReposts);

        String formula;
        if (invalidDenom) {
            formula = zeroViews
                    ? "Not calculable: view count is 0 (division by zero avoided)."
                    : "Not calculable: denominator (views/impressions) unavailable.";
        } else if (calculatedRate == null) {
            formula = "Not calculable: interaction counts unavailable.";
        } else {
            formula = "X".equals(platform)
                    ? "(likes + replies + reposts) / views * 100"
                    : "(likes + comments + shares) / views * 100";
        }

        boolean isDemo = Boolean.TRUE.equals(record.get("is_demo"));
        String source = isDemo
                ? "SAMPLE_DATASET"
                : transparency.get("data_source") != null
                ? String.valueOf(transparency.get("data_source"))
                : ("YOUTUBE".equals(platform) ? "YOUTUBE_DATA_API" : "X_API_V2");

        Instant retrievedAt = parseInstant(record.get("created_at"));

        return new NormalizedContentMetrics(
                String.valueOf(record.getOrDefault("content_id", record.getOrDefault("id", "unknown"))),
                platform,
                String.valueOf(record.getOrDefault("content_type", "post")),
                String.valueOf(record.getOrDefault("title", "Untitled Content")),
                String.valueOf(record.getOrDefault("creator", "Unknown Account")),
                record.get("published_at") != null ? String.valueOf(record.get("published_at")) : null,
                retrievedAt,
                source,
                isDemo,
                views,
                likes,
                comments,
                sharesOrReposts,
                followers,
                duration,
                calculatedRate,
                formula,
                String.valueOf(record.getOrDefault("retrieval_status", "unknown")),
                zeroViews,
                invalidDenom
        );
    }

    public Map<String, Object> platformMetricDefinitions(String platform) {
        Map<String, Object> defs = new LinkedHashMap<>();
        if ("YOUTUBE".equalsIgnoreCase(platform)) {
            defs.put("views", "Public video view count (YouTube Data API v3 statistics.viewCount)");
            defs.put("likes", "Public like count (statistics.likeCount)");
            defs.put("comments", "Public comment count (statistics.commentCount)");
            defs.put("subscribers", "Public channel subscriber count when disclosed");
            defs.put("unavailable_without_oauth", "Watch-time retention, thumbnail CTR, impressions, demographics require YouTube Analytics OAuth");
        } else if ("X".equalsIgnoreCase(platform)) {
            defs.put("views", "Public post impression count only when returned by X API v2");
            defs.put("likes", "Public like count (public_metrics.like_count)");
            defs.put("comments", "Public reply count (public_metrics.reply_count)");
            defs.put("reposts", "Public repost + quote count (public_metrics.retweet_count + quote_count)");
            defs.put("unavailable_without_tier", "Private reach, profile visits, and non-public impressions depend on X API access tier");
        }
        return defs;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object obj) {
        return obj instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private Long toLong(Object val) {
        if (val instanceof Number n) return n.longValue();
        if (val instanceof String s && !s.isBlank()) {
            try { return Long.parseLong(s.trim()); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private Integer toInt(Object val) {
        if (val instanceof Number n) return n.intValue();
        if (val instanceof String s && !s.isBlank()) {
            try { return Integer.parseInt(s.trim()); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private Long firstNonNull(Long a, Long b) {
        return a != null ? a : b;
    }

    private Instant parseInstant(Object obj) {
        if (obj == null) return Instant.now();
        try { return Instant.parse(String.valueOf(obj)); } catch (Exception ignored) { return Instant.now(); }
    }
}
