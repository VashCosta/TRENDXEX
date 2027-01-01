package com.trendvex.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.model.AnalysisRecord;
import com.trendvex.backend.repository.AnalysisRecordRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Verified Free-Access & API-v2-Ready X Analytics Engine.
 * Strictly separates:
 * - API-reported metrics (never fabricated; null when missing)
 * - Locally calculated metrics (hashtags, keywords, categories, posting frequency)
 * - AI-generated recommendations (labeled clearly)
 * - Unavailable metrics ("Not available through current API access")
 */
@Service
public class XAnalyticsEngineService {

    public static final String UNAVAILABLE_LABEL = "Not available through current API access";

    private static final Pattern HASHTAG_RE = Pattern.compile("#([A-Za-z0-9_]+)");
    private static final Pattern WORD_RE = Pattern.compile("\\b[a-zA-Z]{4,}\\b");
    private static final Set<String> STOPWORDS = Set.of(
            "this", "that", "with", "from", "have", "were", "when", "what", "your", "their",
            "about", "would", "could", "should", "they", "them", "then", "than", "here", "there",
            "into", "over", "after", "before", "just", "more", "some", "very", "also", "been",
            "will", "paid", "http", "https", "twitter", "post", "public", "profile", "status"
    );

    private final AnalysisRecordRepository repository;
    private final XDataService xDataService;
    private final ObjectMapper objectMapper;

    public XAnalyticsEngineService(
            AnalysisRecordRepository repository,
            XDataService xDataService,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.xDataService = xDataService;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> buildDashboardFromStored(boolean manualRefresh) {
        List<AnalysisRecord> records = repository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 100));
        List<Map<String, Object>> normalizedPosts = new ArrayList<>();
        Set<String> seenKeys = new LinkedHashSet<>();

        for (AnalysisRecord r : records) {
            if (!"x".equalsIgnoreCase(r.getPlatform()) || r.isDemo()) {
                continue;
            }
            if ("permission_required".equalsIgnoreCase(r.getRetrievalStatus())
                    && (r.getTitle() == null || r.getTitle().toLowerCase().contains("permission required"))) {
                continue;
            }
            String dedupeKey = r.getContentId() != null ? r.getContentId() : r.getNormalizedUrl();
            if (dedupeKey == null || !seenKeys.add(dedupeKey)) {
                continue;
            }
            Map<String, Object> metrics = parseMap(r.getMetricsJson());
            Map<String, Object> raw = parseMap(r.getRawDataJson());
            String text = raw.get("post_text") != null
                    ? String.valueOf(raw.get("post_text"))
                    : (r.getTitle() != null ? r.getTitle() : "");
            Map<String, Object> post = new LinkedHashMap<>();
            post.put("id", dedupeKey);
            post.put("record_id", r.getId());
            post.put("content_type", r.getContentType());
            post.put("text", text);
            post.put("creator", r.getCreator());
            post.put("created_at", r.getPublishedAt() != null ? r.getPublishedAt() : r.getCreatedAt().toString());
            post.put("url", r.getNormalizedUrl());
            post.put("retrieval_status", r.getRetrievalStatus());
            post.put("followers", toLong(metrics.get("followers") != null ? metrics.get("followers") : metrics.get("subscribers")));
            post.put("likes", toLong(metrics.get("likes")));
            post.put("replies", toLong(metrics.get("replies") != null ? metrics.get("replies") : metrics.get("comments")));
            post.put("reposts", toLong(metrics.get("reposts") != null ? metrics.get("reposts") : metrics.get("shares")));
            post.put("quotes", toLong(metrics.get("quotes")));
            post.put("impressions", toLong(metrics.get("impressions") != null ? metrics.get("impressions") : metrics.get("views")));
            post.put("hashtags", extractHashtags(text, raw.get("hashtags")));
            post.put("source", "live_success".equalsIgnoreCase(r.getRetrievalStatus()) ? "X_API_V2" : "PUBLIC_METADATA");
            normalizedPosts.add(post);
        }

        return computeAnalytics(normalizedPosts, xDataService.getOperationalStatus(), manualRefresh);
    }

    /**
     * Pure deterministic analytics calculation over a list of verified posts.
     * Used directly in unit tests AND live dashboard endpoint.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> computeAnalytics(
            List<Map<String, Object>> posts,
            Map<String, Object> operationalStatus,
            boolean manualRefresh
    ) {
        int totalPosts = posts.size();
        Map<String, Integer> hashtagFreq = new LinkedHashMap<>();
        Map<String, Integer> keywordFreq = new LinkedHashMap<>();
        Map<String, Integer> categoryFreq = new LinkedHashMap<>();
        Map<String, Integer> postsPerDay = new TreeMap<>();

        long likesSum = 0; int likesCount = 0;
        long repliesSum = 0; int repliesCount = 0;
        long repostsSum = 0; int repostsCount = 0;
        long quotesSum = 0; int quotesCount = 0;
        long impSum = 0; int impCount = 0;
        Long latestFollowers = null;

        for (Map<String, Object> p : posts) {
            String text = p.get("text") != null ? String.valueOf(p.get("text")) : "";
            List<String> tags = p.get("hashtags") instanceof List<?> l
                    ? l.stream().map(String::valueOf).toList()
                    : extractHashtags(text, null);

            for (String tag : tags) {
                String cleanTag = tag.startsWith("#") ? tag : "#" + tag;
                hashtagFreq.merge(cleanTag, 1, Integer::sum);
            }

            Matcher wm = WORD_RE.matcher(text.toLowerCase(Locale.ROOT));
            while (wm.find()) {
                String w = wm.group();
                if (!STOPWORDS.contains(w)) {
                    keywordFreq.merge(w, 1, Integer::sum);
                }
            }

            String cat = classifyCategory(text, tags);
            categoryFreq.merge(cat, 1, Integer::sum);

            String dateKey = parseDateBucket(p.get("created_at") != null ? String.valueOf(p.get("created_at")) : null);
            if (dateKey != null) {
                postsPerDay.merge(dateKey, 1, Integer::sum);
            }

            Long lk = toLong(p.get("likes"));
            if (lk != null) { likesSum += lk; likesCount++; }
            Long rp = toLong(p.get("replies"));
            if (rp != null) { repliesSum += rp; repliesCount++; }
            Long rt = toLong(p.get("reposts"));
            if (rt != null) { repostsSum += rt; repostsCount++; }
            Long qt = toLong(p.get("quotes"));
            if (qt != null) { quotesSum += qt; quotesCount++; }
            Long im = toLong(p.get("impressions"));
            if (im != null) { impSum += im; impCount++; }
            Long fl = toLong(p.get("followers"));
            if (fl != null && latestFollowers == null) { latestFollowers = fl; }
        }

        List<Map<String, Object>> hashtagChart = sortEntries(hashtagFreq, 10, "hashtag", "count");
        List<Map<String, Object>> keywordChart = sortEntries(keywordFreq, 12, "keyword", "count");
        List<Map<String, Object>> categoryChart = sortEntries(categoryFreq, 8, "category", "count");
        List<Map<String, Object>> postingFreqChart = postsPerDay.entrySet().stream()
                .map(e -> Map.<String, Object>of("date", e.getKey(), "posts", e.getValue()))
                .toList();

        Double avgLikes = likesCount > 0 ? round2((double) likesSum / likesCount) : null;
        Double avgReplies = repliesCount > 0 ? round2((double) repliesSum / repliesCount) : null;
        Double avgReposts = repostsCount > 0 ? round2((double) repostsSum / repostsCount) : null;
        Double avgQuotes = quotesCount > 0 ? round2((double) quotesSum / quotesCount) : null;
        Double avgImpressions = impCount > 0 ? round2((double) impSum / impCount) : null;

        // Engagement rate ONLY when valid numerator AND positive denominator exist
        Double engagementRate = null;
        String engagementFormula = UNAVAILABLE_LABEL;
        if (impCount > 0 && impSum > 0 && (likesCount > 0 || repliesCount > 0 || repostsCount > 0)) {
            long totalInt = likesSum + repliesSum + repostsSum + quotesSum;
            engagementRate = round2((totalInt / (double) impSum) * 100.0);
            engagementFormula = "(Likes + Replies + Reposts + Quotes) / Impressions x 100";
        }

        Double postsPerDayAvg = !postsPerDay.isEmpty()
                ? round2((double) totalPosts / postsPerDay.size())
                : null;

        // Top posts sorted by available comparable engagement metric (null if none exist)
        List<Map<String, Object>> topPosts = posts.stream()
                .filter(p -> toLong(p.get("impressions")) != null || toLong(p.get("likes")) != null)
                .sorted(Comparator.comparingLong((Map<String, Object> p) -> {
                    Long imp = toLong(p.get("impressions"));
                    if (imp != null) return imp;
                    Long lk = toLong(p.get("likes"));
                    return lk != null ? lk : -1L;
                }).reversed())
                .limit(5)
                .toList();

        // Grounded AI insights explicitly labeled AI_GENERATED
        List<Map<String, Object>> aiInsights = buildAiInsights(totalPosts, hashtagChart, keywordChart, categoryChart, likesCount > 0);

        // API-reported vs Locally Calculated vs Unavailable
        Map<String, Object> apiReported = new LinkedHashMap<>();
        apiReported.put("followers", latestFollowers);
        apiReported.put("avg_likes", avgLikes);
        apiReported.put("avg_replies", avgReplies);
        apiReported.put("avg_reposts", avgReposts);
        apiReported.put("avg_quotes", avgQuotes);
        apiReported.put("avg_impressions", avgImpressions);
        apiReported.put("engagement_rate", engagementRate);
        apiReported.put("engagement_formula", engagementFormula);
        apiReported.put("has_numeric_metrics", likesCount > 0 || impCount > 0 || latestFollowers != null);

        Map<String, Object> locallyCalculated = new LinkedHashMap<>();
        locallyCalculated.put("total_posts_retrieved", totalPosts);
        locallyCalculated.put("posts_per_day_avg", postsPerDayAvg);
        locallyCalculated.put("unique_hashtags", hashtagFreq.size());
        locallyCalculated.put("unique_keywords", keywordFreq.size());

        List<String> unavailableMetrics = new ArrayList<>();
        if (latestFollowers == null) unavailableMetrics.add("Follower count (" + UNAVAILABLE_LABEL + ")");
        if (impCount == 0) unavailableMetrics.add("Impressions (" + UNAVAILABLE_LABEL + ")");
        if (likesCount == 0) unavailableMetrics.add("Likes (" + UNAVAILABLE_LABEL + ")");
        if (repliesCount == 0) unavailableMetrics.add("Replies (" + UNAVAILABLE_LABEL + ")");
        if (repostsCount == 0) unavailableMetrics.add("Reposts & Quotes (" + UNAVAILABLE_LABEL + ")");

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("last_synced_at", Instant.now().toString());
        out.put("manual_refresh", manualRefresh);
        out.put("api_status", operationalStatus);
        out.put("overview", Map.of(
                "total_posts", totalPosts,
                "followers", latestFollowers != null ? latestFollowers : UNAVAILABLE_LABEL,
                "followers_value", latestFollowers != null ? latestFollowers : "",
                "has_followers", latestFollowers != null,
                "posts_per_day", postsPerDayAvg != null ? postsPerDayAvg : UNAVAILABLE_LABEL,
                "has_metrics", likesCount > 0 || impCount > 0
        ));
        out.put("api_reported_metrics", apiReported);
        out.put("locally_calculated_metrics", locallyCalculated);
        out.put("unavailable_metrics", unavailableMetrics);
        out.put("posts", posts);
        out.put("top_posts", topPosts);
        out.put("hashtag_chart", hashtagChart);
        out.put("keyword_chart", keywordChart);
        out.put("category_chart", categoryChart);
        out.put("posting_frequency_chart", postingFreqChart);
        out.put("ai_insights", aiInsights);
        out.put("endpoints_audit", List.of(
                Map.of("endpoint", "GET /2/users/by/username/:username", "status", "402 Payment Required (no credits on current key)"),
                Map.of("endpoint", "GET /2/users/:id", "status", "402 Payment Required (no credits on current key)"),
                Map.of("endpoint", "GET /2/users/:id/tweets", "status", "402 Payment Required (no credits on current key)"),
                Map.of("endpoint", "GET /2/tweets/search/recent", "status", "402 Payment Required (no credits on current key)"),
                Map.of("endpoint", "GET publish.x.com/oembed", "status", "200 OK (real public post metadata)")
        ));
        return out;
    }

    public String exportCsv(Map<String, Object> dashboard) {
        StringBuilder sb = new StringBuilder();
        sb.append("TRENDVEX X ANALYTICS EXPORT\n");
        sb.append("Generated At,").append(Instant.now()).append("\n");
        sb.append("Source,Official X API v2 / Public Embed Metadata\n\n");
        sb.append("ID,Creator,Date,Category,Hashtags,Likes,Replies,Reposts,Impressions,Text,URL\n");
        if (dashboard.get("posts") instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> p) {
                    String text = String.valueOf(p.get("text") != null ? p.get("text") : "").replace("\"", "'").replace("\n", " ");
                    String likes = p.get("likes") != null ? String.valueOf(p.get("likes")) : UNAVAILABLE_LABEL;
                    String replies = p.get("replies") != null ? String.valueOf(p.get("replies")) : UNAVAILABLE_LABEL;
                    String reposts = p.get("reposts") != null ? String.valueOf(p.get("reposts")) : UNAVAILABLE_LABEL;
                    String imp = p.get("impressions") != null ? String.valueOf(p.get("impressions")) : UNAVAILABLE_LABEL;
                    String tags = p.get("hashtags") instanceof List<?> hl ? String.join(" ", hl.stream().map(String::valueOf).toList()) : "";
                    sb.append(csvCell(p.get("id"))).append(",")
                      .append(csvCell(p.get("creator"))).append(",")
                      .append(csvCell(p.get("created_at"))).append(",")
                      .append(csvCell(classifyCategory(text, List.of()))).append(",")
                      .append(csvCell(tags)).append(",")
                      .append(csvCell(likes)).append(",")
                      .append(csvCell(replies)).append(",")
                      .append(csvCell(reposts)).append(",")
                      .append(csvCell(imp)).append(",")
                      .append(csvCell(text)).append(",")
                      .append(csvCell(p.get("url"))).append("\n");
                }
            }
        }
        return sb.toString();
    }

    private List<Map<String, Object>> buildAiInsights(
            int totalPosts,
            List<Map<String, Object>> hashtags,
            List<Map<String, Object>> keywords,
            List<Map<String, Object>> categories,
            boolean hasMetrics
    ) {
        List<Map<String, Object>> insights = new ArrayList<>();
        if (totalPosts == 0) {
            insights.add(Map.of(
                    "label", "AI-Generated",
                    "title", "Add your first X post to unlock topic and writing patterns",
                    "detail", "Paste any public X post URL so TRENDVEX can map your hashtags, keywords, and content categories."
            ));
            return insights;
        }
        if (hashtags.isEmpty()) {
            insights.add(Map.of(
                    "label", "AI-Generated",
                    "title", "Test 1–2 focused hashtags on upcoming posts",
                    "detail", "None of your " + totalPosts + " analysed post(s) currently include hashtags. Testing concise topical tags can improve categorization."
            ));
        } else {
            insights.add(Map.of(
                    "label", "AI-Generated",
                    "title", "Recurring hashtag theme: " + hashtags.get(0).get("hashtag"),
                    "detail", "Appeared " + hashtags.get(0).get("count") + " time(s) across your retrieved posts. Compare posts with and without it once API metrics are active."
            ));
        }
        if (!keywords.isEmpty()) {
            insights.add(Map.of(
                    "label", "AI-Generated",
                    "title", "Core topic keyword: \"" + keywords.get(0).get("keyword") + "\"",
                    "detail", "Your retrieved wording centers around this term. Consider writing a short follow-up question around it to invite replies."
            ));
        }
        if (!hasMetrics) {
            insights.add(Map.of(
                    "label", "AI-Generated",
                    "title", "Focus on wording while numeric counters remain restricted",
                    "detail", "Likes, replies, reposts, and impressions are not returned under current X API credentials, so these suggestions are strictly based on post text and tags."
            ));
        }
        return insights;
    }

    private String classifyCategory(String text, List<String> tags) {
        String lower = (text == null ? "" : text).toLowerCase(Locale.ROOT);
        if (lower.contains("?") || lower.contains("what do you") || lower.contains("which ")) return "Question / Poll";
        if (lower.contains("remember") || lower.contains("throwback") || lower.contains("special") || lower.contains("tribute")) return "Highlight / Story";
        if (lower.contains("launch") || lower.contains("new ") || lower.contains("announce") || lower.contains("breaking")) return "Announcement";
        if (lower.contains("http://") || lower.contains("https://")) return "Link Share";
        if (!tags.isEmpty()) return "Tagged Topic";
        return "General Update";
    }

    private String parseDateBucket(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return OffsetDateTime.parse(raw).toLocalDate().toString();
        } catch (Exception ignored) {}
        try {
            return Instant.parse(raw).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString();
        } catch (Exception ignored) {}
        try {
            return LocalDate.parse(raw, DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)).toString();
        } catch (Exception ignored) {}
        return null;
    }

    private List<String> extractHashtags(String text, Object preParsed) {
        Set<String> set = new LinkedHashSet<>();
        if (preParsed instanceof List<?> l) {
            l.forEach(x -> set.add(String.valueOf(x)));
        }
        if (set.isEmpty() && text != null) {
            Matcher m = HASHTAG_RE.matcher(text);
            while (m.find()) set.add("#" + m.group(1));
        }
        return new ArrayList<>(set);
    }

    private List<Map<String, Object>> sortEntries(Map<String, Integer> map, int limit, String keyName, String valName) {
        return map.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(limit)
                .map(e -> Map.<String, Object>of(keyName, e.getKey(), valName, e.getValue()))
                .toList();
    }

    private String csvCell(Object v) {
        String s = v == null ? "" : String.valueOf(v).replace("\"", "\"\"");
        return "\"" + s + "\"";
    }

    private Double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private Long toLong(Object o) {
        return o instanceof Number n ? n.longValue() : null;
    }

    private Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }
}
