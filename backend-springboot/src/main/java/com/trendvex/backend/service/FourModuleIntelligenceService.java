package com.trendvex.backend.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Separates TRENDVEX intelligence into four distinct, honest modules:
 * 1. Content Quality Analysis (deterministic text & metadata checks)
 * 2. Performance Analytics (deterministic calculations over non-null metrics only)
 * 3. External Topic Research (honest availability; never claims trends without live research)
 * 4. Strategic Recommendations (structured opportunity/observation/change/metric/limitations)
 */
@Service
public class FourModuleIntelligenceService {

    private static final Pattern QUESTION_OR_CTA_PATTERN = Pattern.compile(
            "(\\?|\\b(comment|reply|share|tell us|what do you|which one|drop your|let us know|subscribe|follow|watch|vote|poll|thoughts)\\b)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern YEAR_OR_TIME_CONTEXT = Pattern.compile(
            "\\b(202\\d|today|tonight|this week|recap|throwback|final|chapter|remember|first time)\\b",
            Pattern.CASE_INSENSITIVE
    );

    @SuppressWarnings("unchecked")
    public Map<String, Object> buildFourModules(
            String platform,
            String contentType,
            String retrievalStatus,
            String text,
            String publishedAt,
            Map<String, Object> metrics,
            Map<String, Object> rawData,
            boolean hasExternalResearch,
            String externalResearchSummary,
            String externalResearchSource,
            List<Map<String, Object>> validatedRecommendations
    ) {
        String safeText = text == null ? "" : text.trim();
        List<String> hashtags = rawData != null && rawData.get("hashtags") instanceof List<?> hl
                ? hl.stream().map(String::valueOf).toList()
                : List.of();
        List<String> mentions = rawData != null && rawData.get("mentions") instanceof List<?> ml
                ? ml.stream().map(String::valueOf).toList()
                : List.of();
        boolean hasMedia = rawData != null && Boolean.TRUE.equals(rawData.get("has_media"));
        List<?> mediaItems = rawData != null && rawData.get("media_items") instanceof List<?> mi ? mi : List.of();

        // 1. Content Quality Analysis (deterministic, zero fabricated metrics)
        int wordCount = safeText.isEmpty() ? 0 : safeText.split("\\s+").length;
        boolean hasQuestionOrCta = QUESTION_OR_CTA_PATTERN.matcher(safeText).find();
        boolean hasTimeContext = YEAR_OR_TIME_CONTEXT.matcher(safeText).find();
        String hookAssessment = safeText.isEmpty()
                ? "No public post text available to evaluate."
                : (wordCount <= 35 && hasTimeContext
                    ? "Concise opening with clear time/story context."
                    : (wordCount <= 35
                        ? "Short, scannable wording."
                        : "Longer copy—consider putting the main takeaway in the first line."));

        String ctaAssessment = hasQuestionOrCta
                ? "Includes a direct question or invitation for viewers to respond."
                : "No direct question or call-to-action detected in the wording.";

        String hashtagRelevanceNote = hashtags.isEmpty()
                ? "No hashtags included in the post wording."
                : "Contains " + hashtags.size() + " hashtag(s) (" + String.join(", ", hashtags) + "). Live trending status is not checked without external research access.";
        String mentionAnalysisNote = mentions.isEmpty()
                ? "No accounts tagged in this post."
                : "Tags " + mentions.size() + " account(s) (" + String.join(", ", mentions) + "), which can help relevant audiences notice the post.";

        Map<String, Object> contentQuality = new LinkedHashMap<>();
        contentQuality.put("status", safeText.isEmpty() ? "UNAVAILABLE" : "ANALYSED");
        contentQuality.put("dataSourceMode", "public_oembed".equalsIgnoreCase(retrievalStatus) ? "PUBLIC_METADATA" : "LIVE_API");
        contentQuality.put("wordCount", wordCount);
        contentQuality.put("hashtags", hashtags);
        contentQuality.put("mentions", mentions);
        contentQuality.put("hashtagRelevanceNote", hashtagRelevanceNote);
        contentQuality.put("mentionAnalysisNote", mentionAnalysisNote);
        contentQuality.put("hasMedia", hasMedia);
        contentQuality.put("mediaCount", mediaItems.size());
        contentQuality.put("publishedContext", publishedAt != null ? publishedAt : "Date not returned");
        contentQuality.put("hookAssessment", hookAssessment);
        contentQuality.put("ctaAssessment", ctaAssessment);
        contentQuality.put("hasQuestionOrCta", hasQuestionOrCta);
        contentQuality.put("source", "public_oembed".equalsIgnoreCase(retrievalStatus) ? "PUBLIC_METADATA (X Public Embed)" : (platform.toUpperCase() + " Data API"));

        // 2. Performance Analytics (deterministic math over strictly non-null public counters)
        Map<String, Object> publicMetrics = new LinkedHashMap<>();
        publicMetrics.put("followers", firstNonNull(metrics.get("followers"), metrics.get("subscribers")));
        publicMetrics.put("following", metrics.get("following"));
        publicMetrics.put("postCount", firstNonNull(metrics.get("post_count"), metrics.get("video_count")));
        publicMetrics.put("impressions", firstNonNull(metrics.get("impressions"), metrics.get("views")));
        publicMetrics.put("likes", metrics.get("likes"));
        publicMetrics.put("replies", firstNonNull(metrics.get("replies"), metrics.get("comments")));
        publicMetrics.put("reposts", metrics.get("reposts"));
        publicMetrics.put("quotes", metrics.get("quotes"));
        publicMetrics.put("bookmarks", metrics.get("bookmarks"));
        publicMetrics.put("videoViews", metrics.get("video_views"));
        publicMetrics.put("engagementRate", metrics.get("engagement_rate"));
        publicMetrics.put("engagementFormula", metrics.get("engagement_formula"));

        long nonNullCounters = publicMetrics.entrySet().stream()
                .filter(e -> !"engagementFormula".equals(e.getKey()) && e.getValue() != null)
                .count();

        Map<String, Object> performanceAnalytics = new LinkedHashMap<>();
        performanceAnalytics.put("status", nonNullCounters > 0 ? "AVAILABLE" : "UNAVAILABLE");
        performanceAnalytics.put("metricScope", "PUBLIC_ONLY");
        performanceAnalytics.put("privateAnalyticsNotice", "Private account metrics (watch-time retention, audience demographics, link clicks, ad reach) are never mixed with public counters.");
        performanceAnalytics.put("source", "live_success".equalsIgnoreCase(retrievalStatus)
                ? ("YOUTUBE".equalsIgnoreCase(platform) ? "YouTube Data API v3" : "X API v2")
                : "Unavailable without active API v2 credits");
        performanceAnalytics.put("freshnessTimestamp", Instant.now().toString());
        performanceAnalytics.put("availableCounterCount", nonNullCounters);
        performanceAnalytics.put("publicMetrics", publicMetrics);

        // 3. External Topic Research (honest — never asserts trending without live research access)
        Map<String, Object> externalResearch = new LinkedHashMap<>();
        externalResearch.put("status", hasExternalResearch ? "AVAILABLE" : "UNAVAILABLE");
        externalResearch.put("hashtagsChecked", hashtags);
        externalResearch.put("source", hasExternalResearch ? externalResearchSource : "None active");
        externalResearch.put("summary", hasExternalResearch && externalResearchSummary != null && !externalResearchSummary.isBlank()
                ? externalResearchSummary
                : "Live web and X conversation research isn't enabled for this run, so TRENDVEX does not claim whether any hashtag or topic is currently trending.");
        externalResearch.put("retrievedAt", Instant.now().toString());

        // 4. Strategic Recommendations (normalized structured shape)
        List<Map<String, Object>> structuredRecs = new ArrayList<>();
        if (validatedRecommendations != null) {
            for (Map<String, Object> r : validatedRecommendations) {
                Map<String, Object> s = new LinkedHashMap<>();
                s.put("identifiedOpportunity", r.get("identifiedOpportunity") != null ? r.get("identifiedOpportunity") : r.get("action"));
                s.put("supportingObservation", r.get("supportingObservation") != null ? r.get("supportingObservation") : r.get("whyTest"));
                s.put("proposedChange", r.get("proposedChange") != null ? r.get("proposedChange") : r.get("howToImplement"));
                s.put("expectedMetricToObserve", r.get("expectedMetricToObserve") != null ? r.get("expectedMetricToObserve") : r.get("primaryMetric"));
                s.put("limitations", r.get("limitations") != null
                        ? r.get("limitations")
                        : (nonNullCounters == 0
                            ? "Based on wording and post structure only because live X interaction counters aren't available yet."
                            : "Derived from publicly visible stats only; results vary by topic and timing."));
                structuredRecs.add(s);
            }
        }

        Map<String, Object> modules = new LinkedHashMap<>();
        modules.put("contentQuality", contentQuality);
        modules.put("performanceAnalytics", performanceAnalytics);
        modules.put("externalResearch", externalResearch);
        modules.put("strategicRecommendations", structuredRecs);
        return modules;
    }

    private Object firstNonNull(Object a, Object b) {
        return a != null ? a : b;
    }
}
