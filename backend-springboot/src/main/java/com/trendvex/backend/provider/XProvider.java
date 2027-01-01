package com.trendvex.backend.provider;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.dto.ProviderFetchResult;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class XProvider {

    private static final String BASE_URL = "https://api.twitter.com/2";
    private static final String OEMBED_URL = "https://publish.x.com/oembed";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private static final Pattern P_TAG_PATTERN = Pattern.compile("<p[^>]*>(.*?)</p>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern DATE_LINK_PATTERN = Pattern.compile("<a[^>]+status/\\d+[^>]*>([^<]+)</a>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HASHTAG_PATTERN = Pattern.compile("#([A-Za-z0-9_]+)");
    private static final Pattern MENTION_PATTERN = Pattern.compile("@([A-Za-z0-9_]+)");
    private static final Pattern PIC_LINK_PATTERN = Pattern.compile("pic\\.twitter\\.com/[A-Za-z0-9]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUM_ENTITY_PATTERN = Pattern.compile("&#(x?[0-9A-Fa-f]+);");

    private final TrendvexProperties properties;
    private final HttpJsonHelper http;

    public XProvider(TrendvexProperties properties, HttpJsonHelper http) {
        this.properties = properties;
        this.http = http;
    }

    public boolean isConfigured() {
        String token = properties.getXBearerToken();
        return token != null && token.trim().length() > 10;
    }

    public ProviderFetchResult fetchPost(String postId) {
        return fetchPostManaged(postId, null, false);
    }

    public ProviderFetchResult fetchPostMetadataOnly(String postId, String canonicalUrl) {
        ProviderFetchResult oembed = fetchPostViaOEmbed(
                postId, canonicalUrl, null, null, null,
                "Zero-cost PUBLIC_METADATA_ONLY mode active. Paid X API v2 calls are disabled."
        );
        if (oembed != null) {
            return oembed;
        }
        return ProviderFetchResult.failure(
                "api_failure",
                "Could not load public metadata for this X post. It may be deleted, protected, or temporarily unreachable."
        );
    }

    public ProviderFetchResult fetchProfileMetadataOnly(String username) {
        String cleanUsername = username == null ? "" : username.trim().replaceFirst("^@", "");
        ProviderFetchResult oembed = fetchProfileViaOEmbed(
                cleanUsername, null, null, null,
                "Zero-cost PUBLIC_METADATA_ONLY mode active. Paid X API v2 calls are disabled."
        );
        if (oembed != null) {
            return oembed;
        }
        return ProviderFetchResult.failure(
                "api_failure",
                "Could not load public metadata for '@" + cleanUsername + "'. It may be private, suspended, or temporarily unreachable."
        );
    }

    public ProviderFetchResult fetchPost(String postId, String canonicalUrl) {
        return fetchPostManaged(postId, canonicalUrl, false);
    }

    @SuppressWarnings("unchecked")
    public ProviderFetchResult fetchPostManaged(String postId, String canonicalUrl, boolean skipPaidApi) {
        String apiErrorDetail = null;
        String apiErrorStatus = "missing_credentials";
        Integer lastHttpStatus = null;
        Integer rlRemaining = null;
        Long rlReset = null;

        if (!skipPaidApi && isConfigured()) {
            try {
                HttpJsonHelper.HttpResultWithHeaders res = http.getWithHeaders(
                        BASE_URL + "/tweets/" + postId,
                        Map.of(
                                "tweet.fields", "public_metrics,created_at,text,author_id,entities,attachments,lang,conversation_id",
                                "expansions", "author_id,attachments.media_keys",
                                "user.fields", "name,username,profile_image_url,verified,public_metrics,created_at,description",
                                "media.fields", "type,url,preview_image_url,duration_ms,public_metrics"
                        ),
                        Map.of("Authorization", "Bearer " + properties.getXBearerToken()),
                        TIMEOUT
                );

                lastHttpStatus = res.statusCode();
                rlRemaining = parseHeaderInt(res.headers(), "x-rate-limit-remaining");
                rlReset = parseHeaderLong(res.headers(), "x-rate-limit-reset");

                ProviderFetchResult errorResult = mapHttpError(res.statusCode(), res.body(), res.json());
                if (errorResult == null) {
                    Map<String, Object> tweetData = asMap(res.json().get("data"));
                    if (tweetData.isEmpty()) {
                        return ProviderFetchResult.failure("not_found",
                                "Post ID '" + postId + "' was not found on X or may be deleted/private.");
                    }

                    Map<String, Object> includes = asMap(res.json().get("includes"));
                    Map<String, Object> authorInfo = Map.of();
                    if (includes.get("users") instanceof List<?> users && !users.isEmpty() && users.get(0) instanceof Map<?, ?> u) {
                        authorInfo = (Map<String, Object>) u;
                    }

                    String username = asStringOrEmpty(authorInfo.get("username"));
                    String creatorName = firstNonNull(asString(authorInfo.get("name")), asString(authorInfo.get("username")), "X User");

                    Map<String, Object> tweetMetrics = asMap(tweetData.get("public_metrics"));
                    Long likes = toLongOrNull(tweetMetrics.get("like_count"));
                    Long replies = toLongOrNull(tweetMetrics.get("reply_count"));
                    Long reposts = toLongOrNull(tweetMetrics.get("retweet_count"));
                    Long quotes = toLongOrNull(tweetMetrics.get("quote_count"));
                    Long impressions = toLongOrNull(tweetMetrics.get("impression_count"));
                    Long bookmarks = toLongOrNull(tweetMetrics.get("bookmark_count"));

                    Map<String, Object> userMetrics = asMap(authorInfo.get("public_metrics"));
                    Long followers = toLongOrNull(userMetrics.get("followers_count"));
                    Long following = toLongOrNull(userMetrics.get("following_count"));
                    Long postCount = toLongOrNull(userMetrics.get("tweet_count"));

                    // Media lookup with video_views extracted only when genuinely present (never 0 when unavailable)
                    List<Map<String, Object>> mediaItems = extractMediaItems(includes.get("media"));
                    Long videoViews = sumAvailableVideoViews(mediaItems);
                    String thumbnailUrl = firstNonNull(
                            extractFirstMediaPreview(mediaItems),
                            asString(authorInfo.get("profile_image_url"))
                    );

                    Long totalRepostsAndQuotes = (reposts != null || quotes != null)
                            ? (reposts != null ? reposts : 0L) + (quotes != null ? quotes : 0L)
                            : null;

                    String text = asStringOrEmpty(tweetData.get("text"));
                    List<String> hashtags = extractEntityTokens(tweetData.get("entities"), "hashtags", "tag", "#", HASHTAG_PATTERN, text);
                    List<String> mentions = extractEntityTokens(tweetData.get("entities"), "mentions", "username", "@", MENTION_PATTERN, text);
                    int wordCount = text.isEmpty() ? 0 : text.trim().split("\\s+").length;

                    Map<String, Object> metrics = new LinkedHashMap<>();
                    metrics.put("views", impressions);
                    metrics.put("impressions", impressions);
                    metrics.put("likes", likes);
                    metrics.put("comments", replies);
                    metrics.put("replies", replies);
                    metrics.put("reposts", reposts);
                    metrics.put("quotes", quotes);
                    metrics.put("shares", totalRepostsAndQuotes);
                    metrics.put("bookmarks", bookmarks);
                    metrics.put("video_views", videoViews);
                    metrics.put("subscribers", followers);
                    metrics.put("followers", followers);
                    metrics.put("following", following);
                    metrics.put("post_count", postCount);
                    metrics.put("word_count", wordCount);
                    metrics.put("hashtag_count", hashtags.size());
                    metrics.put("mention_count", mentions.size());

                    Map<String, Object> fieldAvailability = buildFieldAvailability(metrics);

                    Map<String, Object> rawData = new LinkedHashMap<>(tweetData);
                    rawData.put("retrieval_mode", "x_api_v2");
                    rawData.put("post_text", text);
                    rawData.put("author_name", creatorName);
                    rawData.put("handle", username);
                    rawData.put("hashtags", hashtags);
                    rawData.put("mentions", mentions);
                    rawData.put("has_media", !mediaItems.isEmpty());
                    rawData.put("media_items", mediaItems);
                    rawData.put("word_count", wordCount);
                    rawData.put("field_availability", fieldAvailability);
                    rawData.put("x_api_http_status", lastHttpStatus);
                    if (rlRemaining != null) rawData.put("x_rate_limit_remaining", rlRemaining);
                    if (rlReset != null) rawData.put("x_rate_limit_reset", rlReset);

                    ProviderFetchResult result = new ProviderFetchResult();
                    result.setSuccess(true);
                    result.setStatus("live_success");
                    result.setContentId(postId);
                    result.setTitle(text.length() > 110 ? text.substring(0, 107) + "..." : text);
                    result.setDescription(text);
                    result.setCreator(!username.isEmpty() ? creatorName + " (@" + username + ")" : creatorName);
                    result.setAuthorUrl(!username.isEmpty() ? "https://x.com/" + username : null);
                    result.setPermalink(!username.isEmpty() ? "https://x.com/" + username + "/status/" + postId : canonicalUrl);
                    result.setPublishedAt(asString(tweetData.get("created_at")));
                    result.setThumbnailUrl(thumbnailUrl);
                    result.setMetrics(metrics);
                    result.setTags(hashtags);
                    result.setRetrievedComments(List.of());
                    result.setRawData(rawData);
                    return result;
                }
                apiErrorStatus = errorResult.getStatus();
                apiErrorDetail = errorResult.getMessage();
            } catch (Exception e) {
                apiErrorStatus = "api_failure";
                apiErrorDetail = "X API error: " + e.getMessage();
            }
        } else if (skipPaidApi) {
            apiErrorStatus = "permission_required";
            apiErrorDetail = "X API v2 is temporarily paused (credit cooldown or rate limit active). Loaded public post metadata via X's embed feed instead.";
        } else {
            apiErrorDetail = "X developer API key isn't connected yet.";
        }

        // Official public oEmbed fallback for content metadata ONLY (never replaces API analytics)
        ProviderFetchResult oembedResult = fetchPostViaOEmbed(postId, canonicalUrl, lastHttpStatus, rlRemaining, rlReset, apiErrorDetail);
        if (oembedResult != null) {
            return oembedResult;
        }

        return ProviderFetchResult.failure(apiErrorStatus, apiErrorDetail);
    }

    public ProviderFetchResult fetchProfile(String username) {
        return fetchProfileManaged(username, false);
    }

    public ProviderFetchResult fetchProfileManaged(String username, boolean skipPaidApi) {
        String cleanUsername = username == null ? "" : username.trim().replaceFirst("^@", "");
        String apiErrorStatus = "missing_credentials";
        String apiErrorDetail = null;
        Integer lastHttpStatus = null;
        Integer rlRemaining = null;
        Long rlReset = null;

        if (!skipPaidApi && isConfigured()) {
            try {
                HttpJsonHelper.HttpResultWithHeaders res = http.getWithHeaders(
                        BASE_URL + "/users/by/username/" + cleanUsername,
                        Map.of("user.fields", "public_metrics,description,profile_image_url,created_at,verified,location,url"),
                        Map.of("Authorization", "Bearer " + properties.getXBearerToken()),
                        TIMEOUT
                );

                lastHttpStatus = res.statusCode();
                rlRemaining = parseHeaderInt(res.headers(), "x-rate-limit-remaining");
                rlReset = parseHeaderLong(res.headers(), "x-rate-limit-reset");

                ProviderFetchResult errorResult = mapHttpError(res.statusCode(), res.body(), res.json());
                if (errorResult == null) {
                    Map<String, Object> data = asMap(res.json().get("data"));
                    if (data.isEmpty()) {
                        return ProviderFetchResult.failure("not_found", "User '@" + username + "' not found on X.");
                    }

                    Map<String, Object> metricsRaw = asMap(data.get("public_metrics"));
                    Long followers = toLongOrNull(metricsRaw.get("followers_count"));
                    Long following = toLongOrNull(metricsRaw.get("following_count"));
                    Long postCount = toLongOrNull(metricsRaw.get("tweet_count"));
                    Long listed = toLongOrNull(metricsRaw.get("listed_count"));
                    String uname = asStringOrEmpty(data.get("username"));

                    Map<String, Object> metrics = new LinkedHashMap<>();
                    metrics.put("subscribers", followers);
                    metrics.put("followers", followers);
                    metrics.put("following", following);
                    metrics.put("post_count", postCount);
                    metrics.put("video_count", postCount);
                    metrics.put("listed_count", listed);
                    metrics.put("views", null);
                    metrics.put("impressions", null);
                    metrics.put("likes", null);
                    metrics.put("comments", null);
                    metrics.put("replies", null);
                    metrics.put("reposts", null);
                    metrics.put("quotes", null);
                    metrics.put("video_views", null);

                    Map<String, Object> rawData = new LinkedHashMap<>(data);
                    rawData.put("retrieval_mode", "x_api_v2");
                    rawData.put("handle", uname);
                    rawData.put("field_availability", buildFieldAvailability(metrics));
                    rawData.put("x_api_http_status", lastHttpStatus);
                    if (rlRemaining != null) rawData.put("x_rate_limit_remaining", rlRemaining);
                    if (rlReset != null) rawData.put("x_rate_limit_reset", rlReset);

                    ProviderFetchResult result = new ProviderFetchResult();
                    result.setSuccess(true);
                    result.setStatus("live_success");
                    result.setContentId(asString(data.get("id")));
                    result.setTitle("@" + uname);
                    result.setDescription(asStringOrEmpty(data.get("description")));
                    result.setCreator(asStringOrEmpty(data.get("name")) + " (@" + uname + ")");
                    result.setAuthorUrl("https://x.com/" + uname);
                    result.setPermalink("https://x.com/" + uname);
                    result.setPublishedAt(asString(data.get("created_at")));
                    result.setThumbnailUrl(asString(data.get("profile_image_url")));
                    result.setMetrics(metrics);
                    result.setRetrievedComments(List.of());
                    result.setRawData(rawData);
                    return result;
                }
                apiErrorStatus = errorResult.getStatus();
                apiErrorDetail = errorResult.getMessage();
            } catch (Exception e) {
                apiErrorStatus = "api_failure";
                apiErrorDetail = "X API error: " + e.getMessage();
            }
        } else if (skipPaidApi) {
            apiErrorStatus = "permission_required";
            apiErrorDetail = "X API v2 is temporarily paused (credit cooldown or rate limit active). Loaded public profile identity instead.";
        } else {
            apiErrorDetail = "X developer API key isn't connected yet.";
        }

        // Official public oEmbed fallback for profile identity ONLY
        ProviderFetchResult profileFallback = fetchProfileViaOEmbed(cleanUsername, lastHttpStatus, rlRemaining, rlReset, apiErrorDetail);
        if (profileFallback != null) {
            return profileFallback;
        }

        return ProviderFetchResult.failure(apiErrorStatus, apiErrorDetail);
    }

    private ProviderFetchResult fetchPostViaOEmbed(
            String postId, String canonicalUrl, Integer lastHttpStatus, Integer rlRemaining, Long rlReset, String apiReason
    ) {
        String targetUrl = (canonicalUrl != null && !canonicalUrl.isBlank())
                ? canonicalUrl
                : "https://x.com/i/status/" + postId;
        try {
            HttpJsonHelper.HttpResult res = http.get(
                    OEMBED_URL,
                    Map.of("url", targetUrl, "omit_script", "true"),
                    Map.of(),
                    TIMEOUT
            );
            if (res.statusCode() != 200) {
                return null;
            }
            Map<String, Object> json = res.json();
            String html = asStringOrEmpty(json.get("html"));
            String authorName = firstNonNull(asString(json.get("author_name")), "X Creator");
            String authorUrl = firstNonNull(asString(json.get("author_url")), targetUrl);
            String resolvedUrl = firstNonNull(asString(json.get("url")), targetUrl);
            String handle = extractHandleFromUrl(authorUrl);

            String rawParagraph = "";
            Matcher pMatcher = P_TAG_PATTERN.matcher(html);
            if (pMatcher.find()) {
                rawParagraph = pMatcher.group(1);
            }
            boolean hasMedia = PIC_LINK_PATTERN.matcher(rawParagraph).find();
            String cleanedHtml = rawParagraph
                    .replaceAll("(?i)<br\\s*/?>", "\n")
                    .replaceAll("<[^>]+>", "");
            String decodedText = decodeHtmlEntities(cleanedHtml)
                    .replaceAll("\\s*pic\\.twitter\\.com/[A-Za-z0-9]+", "")
                    .replaceAll("\\s+", " ")
                    .trim();

            if (decodedText.isEmpty() && authorName.equals("X Creator")) {
                return null;
            }

            String publishedDate = null;
            Matcher dMatcher = DATE_LINK_PATTERN.matcher(html);
            while (dMatcher.find()) {
                publishedDate = decodeHtmlEntities(dMatcher.group(1)).trim();
            }

            List<String> hashtags = extractTokens(HASHTAG_PATTERN, decodedText, "#");
            List<String> mentions = extractTokens(MENTION_PATTERN, decodedText, "@");
            int wordCount = decodedText.isEmpty() ? 0 : decodedText.split("\\s+").length;

            // Public engagement & account counters MUST remain null in oEmbed fallback (never 0)
            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("views", null);
            metrics.put("impressions", null);
            metrics.put("likes", null);
            metrics.put("comments", null);
            metrics.put("replies", null);
            metrics.put("reposts", null);
            metrics.put("quotes", null);
            metrics.put("shares", null);
            metrics.put("bookmarks", null);
            metrics.put("video_views", null);
            metrics.put("subscribers", null);
            metrics.put("followers", null);
            metrics.put("following", null);
            metrics.put("post_count", null);
            metrics.put("word_count", wordCount);
            metrics.put("hashtag_count", hashtags.size());
            metrics.put("mention_count", mentions.size());

            Map<String, Object> rawData = new LinkedHashMap<>();
            rawData.put("retrieval_mode", "public_oembed");
            rawData.put("data_source_mode", "PUBLIC_METADATA");
            rawData.put("post_text", decodedText);
            rawData.put("author_name", authorName);
            rawData.put("handle", handle);
            rawData.put("published_date_text", publishedDate);
            rawData.put("has_media", hasMedia);
            rawData.put("hashtags", hashtags);
            rawData.put("mentions", mentions);
            rawData.put("word_count", wordCount);
            rawData.put("field_availability", buildFieldAvailability(metrics));
            if (lastHttpStatus != null) rawData.put("x_api_http_status", lastHttpStatus);
            if (rlRemaining != null) rawData.put("x_rate_limit_remaining", rlRemaining);
            if (rlReset != null) rawData.put("x_rate_limit_reset", rlReset);
            rawData.put("api_fallback_reason", apiReason);

            String title = decodedText.length() > 110
                    ? decodedText.substring(0, 107) + "..."
                    : (decodedText.isEmpty() ? ("Post by " + authorName) : decodedText);

            ProviderFetchResult result = new ProviderFetchResult();
            result.setSuccess(true);
            result.setStatus("public_oembed");
            result.setMessage("Loaded real public post details from X.");
            result.setContentId(postId);
            result.setTitle(title);
            result.setDescription(decodedText);
            result.setCreator(!handle.isEmpty() ? authorName + " (@" + handle + ")" : authorName);
            result.setAuthorUrl(authorUrl);
            result.setPermalink(resolvedUrl);
            result.setPublishedAt(publishedDate);
            result.setThumbnailUrl(null);
            result.setMetrics(metrics);
            result.setTags(hashtags);
            result.setRetrievedComments(List.of());
            result.setRawData(rawData);
            return result;
        } catch (Exception e) {
            return null;
        }
    }

    private ProviderFetchResult fetchProfileViaOEmbed(
            String cleanUsername, Integer lastHttpStatus, Integer rlRemaining, Long rlReset, String apiReason
    ) {
        if (cleanUsername.isEmpty()) return null;
        String profileUrl = "https://x.com/" + cleanUsername;
        try {
            HttpJsonHelper.HttpResult res = http.get(
                    OEMBED_URL,
                    Map.of("url", profileUrl, "omit_script", "true"),
                    Map.of(),
                    TIMEOUT
            );
            if (res.statusCode() != 200) {
                return null;
            }
            Map<String, Object> json = res.json();
            String resolvedUrl = firstNonNull(asString(json.get("url")), profileUrl);
            String html = asStringOrEmpty(json.get("html"));
            String displayName = cleanUsername;
            Matcher m = Pattern.compile("Posts by\\s+([^<]+)", Pattern.CASE_INSENSITIVE).matcher(html);
            if (m.find()) {
                displayName = decodeHtmlEntities(m.group(1)).trim();
            }

            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("subscribers", null);
            metrics.put("followers", null);
            metrics.put("following", null);
            metrics.put("post_count", null);
            metrics.put("video_count", null);
            metrics.put("views", null);
            metrics.put("impressions", null);
            metrics.put("likes", null);
            metrics.put("comments", null);
            metrics.put("replies", null);
            metrics.put("reposts", null);
            metrics.put("quotes", null);
            metrics.put("video_views", null);

            Map<String, Object> rawData = new LinkedHashMap<>();
            rawData.put("retrieval_mode", "public_oembed");
            rawData.put("data_source_mode", "PUBLIC_METADATA");
            rawData.put("handle", cleanUsername);
            rawData.put("display_name", displayName);
            rawData.put("field_availability", buildFieldAvailability(metrics));
            if (lastHttpStatus != null) rawData.put("x_api_http_status", lastHttpStatus);
            if (rlRemaining != null) rawData.put("x_rate_limit_remaining", rlRemaining);
            if (rlReset != null) rawData.put("x_rate_limit_reset", rlReset);
            rawData.put("api_fallback_reason", apiReason);

            ProviderFetchResult result = new ProviderFetchResult();
            result.setSuccess(true);
            result.setStatus("public_oembed");
            result.setMessage("Loaded real public post details from X.");
            result.setContentId(cleanUsername);
            result.setTitle(displayName + " (@" + cleanUsername + ")");
            result.setDescription("Public X profile for " + displayName + " (@" + cleanUsername + ").");
            result.setCreator(displayName + " (@" + cleanUsername + ")");
            result.setAuthorUrl(resolvedUrl);
            result.setPermalink(resolvedUrl);
            result.setMetrics(metrics);
            result.setRetrievedComments(List.of());
            result.setRawData(rawData);
            return result;
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extractMediaItems(Object mediaObj) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (!(mediaObj instanceof List<?> list)) {
            return out;
        }
        for (Object item : list) {
            if (item instanceof Map<?, ?> m) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("media_key", asString(m.get("media_key")));
                row.put("type", asString(m.get("type")));
                row.put("url", asString(m.get("url")));
                row.put("preview_image_url", asString(m.get("preview_image_url")));
                row.put("duration_ms", toLongOrNull(m.get("duration_ms")));
                Map<String, Object> pm = asMap(m.get("public_metrics"));
                row.put("view_count", toLongOrNull(pm.get("view_count")));
                out.add(row);
            }
        }
        return out;
    }

    private Long sumAvailableVideoViews(List<Map<String, Object>> mediaItems) {
        long sum = 0L;
        boolean foundAny = false;
        for (Map<String, Object> item : mediaItems) {
            String type = asStringOrEmpty(item.get("type")).toLowerCase();
            if ("video".equals(type) || "animated_gif".equals(type)) {
                Long vc = toLongOrNull(item.get("view_count"));
                if (vc != null) {
                    sum += vc;
                    foundAny = true;
                }
            }
        }
        return foundAny ? sum : null;
    }

    private String extractFirstMediaPreview(List<Map<String, Object>> mediaItems) {
        for (Map<String, Object> m : mediaItems) {
            String p = firstNonNull(asString(m.get("preview_image_url")), asString(m.get("url")));
            if (p != null) return p;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private List<String> extractEntityTokens(
            Object entitiesObj, String listKey, String fieldKey, String prefix, Pattern fallbackPattern, String text
    ) {
        Set<String> tokens = new LinkedHashSet<>();
        if (entitiesObj instanceof Map<?, ?> entities && entities.get(listKey) instanceof List<?> items) {
            for (Object item : items) {
                if (item instanceof Map<?, ?> im && im.get(fieldKey) != null) {
                    tokens.add(prefix + im.get(fieldKey));
                }
            }
        }
        if (tokens.isEmpty()) {
            tokens.addAll(extractTokens(fallbackPattern, text, prefix));
        }
        return new ArrayList<>(tokens);
    }

    private Map<String, Object> buildFieldAvailability(Map<String, Object> metrics) {
        List<String> available = new ArrayList<>();
        List<String> unavailable = new ArrayList<>();
        for (Map.Entry<String, Object> e : metrics.entrySet()) {
            if (e.getValue() != null) {
                available.add(e.getKey());
            } else {
                unavailable.add(e.getKey());
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("available_fields", available);
        out.put("unavailable_fields", unavailable);
        return out;
    }

    private ProviderFetchResult mapHttpError(int statusCode, String body, Map<String, Object> json) {
        if (statusCode == 200) {
            return null;
        }
        if (statusCode == 429) {
            return ProviderFetchResult.failure("rate_limited",
                    "X API rate limit reached. Please retry after the reset window.");
        }
        if (statusCode == 402) {
            String detail = asString(json.get("detail"));
            String billingUrl = asString(json.get("billing_url"));
            String msg = "X API returned 402 Payment Required"
                    + (detail != null ? " (" + detail + ")" : "")
                    + ". Add API credits or upgrade your developer tier"
                    + (billingUrl != null ? " at " + billingUrl : " at https://console.x.com")
                    + ".";
            return ProviderFetchResult.failure("permission_required", msg);
        }
        if (statusCode == 401 || statusCode == 403) {
            return ProviderFetchResult.failure("permission_required",
                    "X API returned " + statusCode + " Unauthorized/Forbidden. Verify your Bearer token and endpoint permissions.");
        }
        return ProviderFetchResult.failure("api_failure",
                "X API error (" + statusCode + "): " + body);
    }

    private String extractHandleFromUrl(String url) {
        if (url == null) return "";
        String cleaned = url.replaceFirst("^https?://(www\\.)?(x|twitter)\\.com/", "");
        int slash = cleaned.indexOf('/');
        return slash >= 0 ? cleaned.substring(0, slash) : cleaned;
    }

    private List<String> extractTokens(Pattern pattern, String text, String prefix) {
        Set<String> tokens = new LinkedHashSet<>();
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            tokens.add(prefix + m.group(1));
        }
        return new ArrayList<>(tokens);
    }

    private String decodeHtmlEntities(String input) {
        if (input == null || input.isEmpty()) return "";
        String out = input
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&mdash;", "—")
                .replace("&ndash;", "–")
                .replace("&nbsp;", " ");
        Matcher num = NUM_ENTITY_PATTERN.matcher(out);
        StringBuffer sb = new StringBuffer();
        while (num.find()) {
            String code = num.group(1);
            try {
                int cp = code.startsWith("x") || code.startsWith("X")
                        ? Integer.parseInt(code.substring(1), 16)
                        : Integer.parseInt(code, 10);
                num.appendReplacement(sb, Matcher.quoteReplacement(new String(Character.toChars(cp))));
            } catch (Exception ignored) {
                num.appendReplacement(sb, Matcher.quoteReplacement(num.group(0)));
            }
        }
        num.appendTail(sb);
        return sb.toString();
    }

    private Integer parseHeaderInt(Map<String, String> headers, String key) {
        if (headers == null || !headers.containsKey(key)) return null;
        try {
            return Integer.parseInt(headers.get(key).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Long parseHeaderLong(Map<String, String> headers, String key) {
        if (headers == null || !headers.containsKey(key)) return null;
        try {
            return Long.parseLong(headers.get(key).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * GET /2/users/:id with explicit user.fields.
     */
    public ProviderFetchResult fetchUserById(String userId) {
        if (!isConfigured()) {
            return ProviderFetchResult.failure("missing_credentials", "X Bearer token is not configured.");
        }
        try {
            HttpJsonHelper.HttpResultWithHeaders res = http.getWithHeaders(
                    BASE_URL + "/users/" + userId,
                    Map.of("user.fields", "description,profile_image_url,public_metrics,created_at,verified"),
                    Map.of("Authorization", "Bearer " + properties.getXBearerToken()),
                    TIMEOUT
            );
            ProviderFetchResult err = mapHttpError(res.statusCode(), res.body(), res.json());
            if (err != null) {
                return err;
            }
            Map<String, Object> data = asMap(res.json().get("data"));
            if (data.isEmpty()) {
                return ProviderFetchResult.failure("not_found", "User ID '" + userId + "' not found on X.");
            }
            Map<String, Object> pm = asMap(data.get("public_metrics"));
            String uname = asStringOrEmpty(data.get("username"));
            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("followers", toLongOrNull(pm.get("followers_count")));
            metrics.put("subscribers", toLongOrNull(pm.get("followers_count")));
            metrics.put("following", toLongOrNull(pm.get("following_count")));
            metrics.put("post_count", toLongOrNull(pm.get("tweet_count")));
            metrics.put("listed_count", toLongOrNull(pm.get("listed_count")));

            ProviderFetchResult result = new ProviderFetchResult();
            result.setSuccess(true);
            result.setStatus("live_success");
            result.setContentId(asString(data.get("id")));
            result.setTitle("@" + uname);
            result.setDescription(asStringOrEmpty(data.get("description")));
            result.setCreator(asStringOrEmpty(data.get("name")) + " (@" + uname + ")");
            result.setAuthorUrl("https://x.com/" + uname);
            result.setPermalink("https://x.com/" + uname);
            result.setPublishedAt(asString(data.get("created_at")));
            result.setThumbnailUrl(asString(data.get("profile_image_url")));
            result.setMetrics(metrics);
            result.setRawData(new LinkedHashMap<>(data));
            return result;
        } catch (Exception e) {
            return ProviderFetchResult.failure("api_failure", "X API connection failure: " + e.getMessage());
        }
    }

    /**
     * GET /2/users/:id/tweets with next_token pagination and deduplication.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchUserTweetsPaginated(String userId, int maxPages, int pageSize) {
        return fetchTweetsLoop(BASE_URL + "/users/" + userId + "/tweets", Map.of(
                "tweet.fields", "created_at,public_metrics,entities,author_id,attachments,lang",
                "expansions", "attachments.media_keys",
                "media.fields", "type,url,preview_image_url,duration_ms,public_metrics",
                "max_results", String.valueOf(Math.max(5, Math.min(pageSize, 100)))
        ), maxPages);
    }

    /**
     * GET /2/tweets/search/recent with next_token pagination and deduplication.
     */
    public Map<String, Object> searchRecentTweetsPaginated(String query, int maxPages, int pageSize) {
        return fetchTweetsLoop(BASE_URL + "/tweets/search/recent", Map.of(
                "query", query,
                "tweet.fields", "created_at,public_metrics,entities,author_id,attachments,lang",
                "expansions", "author_id,attachments.media_keys",
                "user.fields", "name,username,profile_image_url,public_metrics,verified",
                "media.fields", "type,url,preview_image_url,duration_ms,public_metrics",
                "max_results", String.valueOf(Math.max(10, Math.min(pageSize, 100)))
        ), maxPages);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchTweetsLoop(String endpoint, Map<String, String> baseParams, int maxPages) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!isConfigured()) {
            out.put("success", false);
            out.put("status", "missing_credentials");
            out.put("error", "X Bearer token is not configured.");
            out.put("posts", List.of());
            return out;
        }
        Map<String, Map<String, Object>> dedupedPosts = new LinkedHashMap<>();
        String nextToken = null;
        int pages = 0;
        String lastStatus = "live_success";
        String lastError = null;
        int limitPages = Math.max(1, Math.min(maxPages, 5));

        try {
            while (pages < limitPages) {
                Map<String, String> params = new LinkedHashMap<>(baseParams);
                if (nextToken != null && !nextToken.isBlank()) {
                    params.put("pagination_token", nextToken);
                }
                HttpJsonHelper.HttpResultWithHeaders res = http.getWithHeaders(
                        endpoint,
                        params,
                        Map.of("Authorization", "Bearer " + properties.getXBearerToken()),
                        TIMEOUT
                );
                pages++;
                ProviderFetchResult err = mapHttpError(res.statusCode(), res.body(), res.json());
                if (err != null) {
                    lastStatus = err.getStatus();
                    lastError = err.getMessage();
                    break;
                }
                if (res.json().get("data") instanceof List<?> list) {
                    for (Object item : list) {
                        if (item instanceof Map<?, ?> tm) {
                            String id = asString(tm.get("id"));
                            if (id == null || dedupedPosts.containsKey(id)) continue;
                            dedupedPosts.put(id, normalizeApiTweet((Map<String, Object>) tm));
                        }
                    }
                }
                Map<String, Object> meta = asMap(res.json().get("meta"));
                nextToken = asString(meta.get("next_token"));
                if (nextToken == null || nextToken.isBlank()) {
                    break;
                }
            }
        } catch (Exception e) {
            lastStatus = "api_failure";
            lastError = "X API connection failure: " + e.getMessage();
        }

        out.put("success", "live_success".equals(lastStatus) || !dedupedPosts.isEmpty());
        out.put("partial", !dedupedPosts.isEmpty() && !"live_success".equals(lastStatus));
        out.put("status", lastStatus);
        out.put("error", lastError);
        out.put("pages_fetched", pages);
        out.put("posts", new ArrayList<>(dedupedPosts.values()));
        return out;
    }

    private Map<String, Object> normalizeApiTweet(Map<String, Object> tm) {
        String id = asStringOrEmpty(tm.get("id"));
        String text = asStringOrEmpty(tm.get("text"));
        Map<String, Object> pm = asMap(tm.get("public_metrics"));
        List<String> hashtags = extractEntityTokens(tm.get("entities"), "hashtags", "tag", "#", HASHTAG_PATTERN, text);
        List<String> mentions = extractEntityTokens(tm.get("entities"), "mentions", "username", "@", MENTION_PATTERN, text);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("text", text);
        row.put("created_at", asString(tm.get("created_at")));
        row.put("url", "https://x.com/i/status/" + id);
        row.put("author_id", asString(tm.get("author_id")));
        row.put("lang", asString(tm.get("lang")));
        row.put("hashtags", hashtags);
        row.put("mentions", mentions);
        row.put("likes", toLongOrNull(pm.get("like_count")));
        row.put("replies", toLongOrNull(pm.get("reply_count")));
        row.put("reposts", toLongOrNull(pm.get("retweet_count")));
        row.put("quotes", toLongOrNull(pm.get("quote_count")));
        row.put("impressions", toLongOrNull(pm.get("impression_count")));
        row.put("source", "X_API_V2");
        return row;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object obj) {
        return obj instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private String asString(Object obj) {
        return obj == null ? null : String.valueOf(obj);
    }

    private String asStringOrEmpty(Object obj) {
        return obj == null ? "" : String.valueOf(obj);
    }

    private Long toLongOrNull(Object obj) {
        if (obj instanceof Number n) {
            return n.longValue();
        }
        return null;
    }

    private String firstNonNull(String... values) {
        for (String v : values) {
            if (v != null && !v.isEmpty()) {
                return v;
            }
        }
        return null;
    }
}
