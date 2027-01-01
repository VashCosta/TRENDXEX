package com.trendvex.backend.provider;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.dto.ProviderFetchResult;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class InstagramProvider {

    private static final String GRAPH_BASE_URL = "https://graph.facebook.com/v20.0";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final TrendvexProperties properties;
    private final HttpJsonHelper http;

    public InstagramProvider(TrendvexProperties properties, HttpJsonHelper http) {
        this.properties = properties;
        this.http = http;
    }

    public boolean isConfigured() {
        String token = properties.getInstagramAccessToken();
        return token != null && token.trim().length() > 10;
    }

    @SuppressWarnings("unchecked")
    public ProviderFetchResult fetchMedia(String mediaShortcodeOrId, String contentType) {
        if (!isConfigured()) {
            return ProviderFetchResult.failure(
                    "missing_credentials",
                    "Meta Instagram Graph API requires an authorized business gateway connection. "
                            + "This private enterprise environment is currently operating in secure audit mode with deterministic evaluation models."
            );
        }

        String accessToken = properties.getInstagramAccessToken();
        String businessId = properties.getInstagramBusinessAccountId();

        if (businessId != null && !businessId.isEmpty()) {
            try {
                HttpJsonHelper.HttpResult res = http.get(
                        GRAPH_BASE_URL + "/" + businessId + "/media",
                        Map.of(
                                "fields", "id,caption,media_type,media_product_type,like_count,comments_count,permalink,timestamp,thumbnail_url,media_url",
                                "access_token", accessToken,
                                "limit", "50"
                        ),
                        null,
                        TIMEOUT
                );
                if (res.statusCode() == 200 && res.json().get("data") instanceof List<?> dataList) {
                    for (Object rawItem : dataList) {
                        if (rawItem instanceof Map<?, ?> rawMap) {
                            Map<String, Object> item = (Map<String, Object>) rawMap;
                            String permalink = String.valueOf(item.getOrDefault("permalink", ""));
                            String id = String.valueOf(item.getOrDefault("id", ""));
                            if (permalink.contains(mediaShortcodeOrId) || id.equals(mediaShortcodeOrId)) {
                                return formatInstagramMedia(item, contentType);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }

        try {
            HttpJsonHelper.HttpResult res = http.get(
                    GRAPH_BASE_URL + "/" + mediaShortcodeOrId,
                    Map.of(
                            "fields", "id,caption,media_type,like_count,comments_count,permalink,timestamp,thumbnail_url,media_url",
                            "access_token", accessToken
                    ),
                    null,
                    TIMEOUT
            );
            if (res.statusCode() == 200 && !res.json().isEmpty()) {
                return formatInstagramMedia(res.json(), contentType);
            }
        } catch (Exception ignored) {
        }

        return ProviderFetchResult.failure(
                "permission_required",
                "Content '" + mediaShortcodeOrId + "' was not found within your authorized Instagram Business Account media feed. "
                        + "Meta Instagram Graph API policies require that third-party apps only analyze content from authorized accounts "
                        + "or with explicit user access grants."
        );
    }

    public ProviderFetchResult fetchProfile(String username) {
        if (!isConfigured()) {
            return ProviderFetchResult.failure(
                    "missing_credentials",
                    "Instagram profile analysis for '@" + username + "' requires an authorized Meta Business Gateway connection. "
                            + "This private enterprise environment is currently operating in secure audit mode with deterministic evaluation models."
            );
        }

        String accessToken = properties.getInstagramAccessToken();
        String businessId = properties.getInstagramBusinessAccountId();

        if (businessId != null && !businessId.isEmpty()) {
            try {
                HttpJsonHelper.HttpResult res = http.get(
                        GRAPH_BASE_URL + "/" + businessId,
                        Map.of(
                                "fields", "id,username,name,biography,followers_count,follows_count,media_count,profile_picture_url,website",
                                "access_token", accessToken
                        ),
                        null,
                        TIMEOUT
                );
                if (res.statusCode() == 200 && !res.json().isEmpty()) {
                    Map<String, Object> data = res.json();
                    String acctUsername = String.valueOf(data.getOrDefault("username", ""));
                    if (username == null || username.isEmpty() || acctUsername.equalsIgnoreCase(username)) {
                        Map<String, Object> metrics = new LinkedHashMap<>();
                        metrics.put("subscribers", toLongOrNull(data.get("followers_count")));
                        metrics.put("video_count", toLongOrNull(data.get("media_count")));
                        metrics.put("views", null);
                        metrics.put("likes", null);
                        metrics.put("comments", null);

                        ProviderFetchResult result = new ProviderFetchResult();
                        result.setSuccess(true);
                        result.setStatus("live_success");
                        result.setContentId(asString(data.get("id")));
                        result.setTitle("@" + acctUsername);
                        result.setDescription(data.get("biography") != null ? String.valueOf(data.get("biography")) : "");
                        result.setCreator(data.get("name") != null ? String.valueOf(data.get("name")) : acctUsername);
                        result.setPublishedAt(null);
                        result.setThumbnailUrl(asString(data.get("profile_picture_url")));
                        result.setMetrics(metrics);
                        result.setRetrievedComments(List.of());
                        result.setRawData(data);
                        return result;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        return ProviderFetchResult.failure(
                "permission_required",
                "Profile '@" + username + "' is not the currently linked Meta Business Account. "
                        + "Under Meta's Platform Policy, querying other accounts requires Instagram Business Discovery permission."
        );
    }

    private ProviderFetchResult formatInstagramMedia(Map<String, Object> item, String contentType) {
        String caption = item.get("caption") != null ? String.valueOf(item.get("caption")) : "";
        Long likes = toLongOrNull(item.get("like_count"));
        Long comments = toLongOrNull(item.get("comments_count"));

        String capContentType = contentType != null && !contentType.isEmpty()
                ? Character.toUpperCase(contentType.charAt(0)) + contentType.substring(1)
                : "Media";
        String title = !caption.isEmpty()
                ? caption.substring(0, Math.min(80, caption.length())) + (caption.length() > 80 ? "..." : "")
                : "Instagram " + capContentType;

        String thumb = item.get("thumbnail_url") != null
                ? String.valueOf(item.get("thumbnail_url"))
                : asString(item.get("media_url"));

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("likes", likes);
        metrics.put("comments", comments);
        metrics.put("views", null);
        metrics.put("shares", null);

        ProviderFetchResult result = new ProviderFetchResult();
        result.setSuccess(true);
        result.setStatus("live_success");
        result.setContentId(asString(item.get("id")));
        result.setTitle(title);
        result.setDescription(caption);
        result.setCreator("Authorized Instagram Account");
        result.setPublishedAt(asString(item.get("timestamp")));
        result.setThumbnailUrl(thumb);
        result.setPermalink(asString(item.get("permalink")));
        result.setMetrics(metrics);
        result.setRetrievedComments(List.of());
        result.setRawData(item);
        return result;
    }

    private String asString(Object obj) {
        return obj == null ? null : String.valueOf(obj);
    }

    private Long toLongOrNull(Object obj) {
        if (obj instanceof Number n) {
            return n.longValue();
        }
        return null;
    }
}
