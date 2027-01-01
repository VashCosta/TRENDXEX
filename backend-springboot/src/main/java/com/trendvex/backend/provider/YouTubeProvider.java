package com.trendvex.backend.provider;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.dto.ProviderFetchResult;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class YouTubeProvider {

    private static final String BASE_URL = "https://www.googleapis.com/youtube/v3";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final Pattern ISO_DURATION_PATTERN =
            Pattern.compile("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?");

    private final TrendvexProperties properties;
    private final HttpJsonHelper http;

    public YouTubeProvider(TrendvexProperties properties, HttpJsonHelper http) {
        this.properties = properties;
        this.http = http;
    }

    public boolean isConfigured() {
        String key = properties.getYoutubeApiKey();
        return key != null && key.trim().length() > 5;
    }

    public Integer parseIso8601Duration(String durationStr) {
        if (durationStr == null || durationStr.isEmpty()) {
            return null;
        }
        Matcher m = ISO_DURATION_PATTERN.matcher(durationStr);
        if (!m.matches()) {
            return null;
        }
        int hours = m.group(1) != null ? Integer.parseInt(m.group(1)) : 0;
        int minutes = m.group(2) != null ? Integer.parseInt(m.group(2)) : 0;
        int seconds = m.group(3) != null ? Integer.parseInt(m.group(3)) : 0;
        return hours * 3600 + minutes * 60 + seconds;
    }

    @SuppressWarnings("unchecked")
    public ProviderFetchResult fetchVideoOrShort(String videoId) {
        if (!isConfigured()) {
            return ProviderFetchResult.failure(
                    "missing_credentials",
                    "Live YouTube data collection requires an authorized enterprise gateway connection. This private deployment is operating in secure audit mode with deterministic evaluation models."
            );
        }

        try {
            String apiKey = properties.getYoutubeApiKey();
            HttpJsonHelper.HttpResult res = http.get(
                    BASE_URL + "/videos",
                    Map.of(
                            "part", "snippet,statistics,contentDetails",
                            "id", videoId,
                            "key", apiKey
                    ),
                    null,
                    TIMEOUT
            );

            if (res.statusCode() == 403) {
                Map<String, Object> err = asMap(res.json().get("error"));
                String reason = String.valueOf(err.getOrDefault("message", "YouTube API quota exceeded or forbidden."));
                return ProviderFetchResult.failure("api_failure", "YouTube API 403 Forbidden: " + reason);
            }

            if (res.statusCode() != 200) {
                return ProviderFetchResult.failure("api_failure",
                        "YouTube API returned status " + res.statusCode() + ": " + res.body());
            }

            List<Map<String, Object>> items = asList(res.json().get("items"));
            if (items.isEmpty()) {
                return ProviderFetchResult.failure("not_found",
                        "No YouTube video found with ID '" + videoId + "'. It may be private or deleted.");
            }

            Map<String, Object> item = items.get(0);
            Map<String, Object> snippet = asMap(item.get("snippet"));
            Map<String, Object> statistics = asMap(item.get("statistics"));
            Map<String, Object> contentDetails = asMap(item.get("contentDetails"));

            Long views = parseLongOrNull(statistics.get("viewCount"));
            Long likes = parseLongOrNull(statistics.get("likeCount"));
            Long commentsCount = parseLongOrNull(statistics.get("commentCount"));

            String durationRaw = asString(contentDetails.get("duration"));
            Integer durationSeconds = parseIso8601Duration(durationRaw);

            Map<String, Object> thumbnails = asMap(snippet.get("thumbnails"));
            String thumbUrl = firstNonNull(
                    asString(asMap(thumbnails.get("maxres")).get("url")),
                    asString(asMap(thumbnails.get("high")).get("url")),
                    asString(asMap(thumbnails.get("medium")).get("url")),
                    asString(asMap(thumbnails.get("default")).get("url"))
            );

            List<String> comments = new ArrayList<>();
            if (commentsCount != null && commentsCount > 0) {
                try {
                    HttpJsonHelper.HttpResult commentRes = http.get(
                            BASE_URL + "/commentThreads",
                            Map.of(
                                    "part", "snippet",
                                    "videoId", videoId,
                                    "maxResults", "30",
                                    "order", "relevance",
                                    "key", apiKey
                            ),
                            null,
                            TIMEOUT
                    );
                    if (commentRes.statusCode() == 200) {
                        for (Map<String, Object> cItem : asList(commentRes.json().get("items"))) {
                            Map<String, Object> top = asMap(asMap(asMap(cItem.get("snippet")).get("topLevelComment")).get("snippet"));
                            String text = firstNonNull(asString(top.get("textDisplay")), asString(top.get("textOriginal")));
                            if (text != null && !text.isEmpty()) {
                                comments.add(text);
                            }
                        }
                    }
                } catch (Exception ignored) {
                    // Non-fatal if comments fail or are disabled
                }
            }

            List<String> tags = snippet.get("tags") instanceof List<?> rawTags
                    ? rawTags.stream().map(String::valueOf).toList()
                    : List.of();

            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("views", views);
            metrics.put("likes", likes);
            metrics.put("comments", commentsCount);
            metrics.put("shares", null);
            metrics.put("duration_seconds", durationSeconds);

            Map<String, Object> rawData = new LinkedHashMap<>();
            rawData.put("id", videoId);
            rawData.put("categoryId", snippet.get("categoryId"));
            rawData.put("tags", tags);

            // Enrich single video with owning channel's subscriber count & recent uploads for fair benchmarking
            String channelId = asString(snippet.get("channelId"));
            if (channelId != null && !channelId.isEmpty()) {
                try {
                    ProviderFetchResult channelData = fetchChannel(channelId);
                    if (channelData.isSuccess() && channelData.getMetrics() != null) {
                        metrics.put("subscribers", channelData.getMetrics().get("subscribers"));
                        metrics.put("video_count", channelData.getMetrics().get("video_count"));
                        Object rvObj = channelData.getRawData() != null
                                ? channelData.getRawData().get("recent_videos")
                                : null;
                        List<Map<String, Object>> combined = new ArrayList<>();

                        Map<String, Object> targetEntry = new LinkedHashMap<>();
                        targetEntry.put("content_id", videoId);
                        targetEntry.put("title", asString(snippet.get("title")));
                        targetEntry.put("published_at", asString(snippet.get("publishedAt")));
                        targetEntry.put("thumbnail_url", thumbUrl);
                        targetEntry.put("duration_seconds", durationSeconds);
                        targetEntry.put("permalink", "https://www.youtube.com/watch?v=" + videoId);
                        targetEntry.put("views", views);
                        targetEntry.put("likes", likes);
                        targetEntry.put("comments", commentsCount);
                        targetEntry.put("shares", null);
                        targetEntry.put("is_target", true);
                        Double targetEr = null;
                        if (views != null && views > 0 && (likes != null || commentsCount != null)) {
                            long inter = (likes != null ? likes : 0L) + (commentsCount != null ? commentsCount : 0L);
                            targetEr = Math.round(((inter / (double) views) * 100.0) * 100.0) / 100.0;
                        }
                        targetEntry.put("engagement_rate", targetEr);
                        combined.add(targetEntry);

                        if (rvObj instanceof List<?> rvList) {
                            for (Object obj : rvList) {
                                if (obj instanceof Map<?, ?> mObj) {
                                    String cid = asString(mObj.get("content_id"));
                                    if (cid != null && cid.equals(videoId)) continue;
                                    Map<String, Object> copy = new LinkedHashMap<>();
                                    mObj.forEach((k, v) -> copy.put(String.valueOf(k), v));
                                    copy.put("is_target", false);
                                    combined.add(copy);
                                }
                            }
                        }
                        rawData.put("recent_videos", combined);
                        rawData.put("channel_title", channelData.getTitle());
                        rawData.put("channel_thumbnail", channelData.getThumbnailUrl());
                        rawData.put("channel_total_views", channelData.getMetrics().get("views"));
                    }
                } catch (Exception ignored) {
                    // Best-effort channel benchmark enrichment
                }
            }

            ProviderFetchResult result = new ProviderFetchResult();
            result.setSuccess(true);
            result.setStatus("live_success");
            result.setContentId(videoId);
            result.setTitle(asString(snippet.get("title")));
            result.setDescription(asStringOrEmpty(snippet.get("description")));
            result.setCreator(asString(snippet.get("channelTitle")));
            result.setChannelId(asString(snippet.get("channelId")));
            result.setPublishedAt(asString(snippet.get("publishedAt")));
            result.setThumbnailUrl(thumbUrl);
            result.setDurationSeconds(durationSeconds);
            result.setTags(tags);
            result.setMetrics(metrics);
            result.setRetrievedComments(comments);
            result.setRawData(rawData);
            return result;
        } catch (Exception e) {
            return ProviderFetchResult.failure("api_failure", "YouTube API request error: " + e.getMessage());
        }
    }

    public ProviderFetchResult fetchChannel(String channelIdentifier) {
        if (!isConfigured()) {
            return ProviderFetchResult.failure(
                    "missing_credentials",
                    "YouTube channel telemetry requires an authorized enterprise gateway connection. This private deployment is operating in secure audit mode with deterministic evaluation models."
            );
        }

        try {
            String apiKey = properties.getYoutubeApiKey();
            Map<String, String> params = new LinkedHashMap<>();
            params.put("part", "snippet,statistics,contentDetails");
            params.put("key", apiKey);

            if (channelIdentifier.startsWith("@")) {
                params.put("forHandle", channelIdentifier.substring(1));
            } else if (channelIdentifier.startsWith("UC") && channelIdentifier.length() == 24) {
                params.put("id", channelIdentifier);
            } else {
                params.put("forUsername", channelIdentifier);
            }

            HttpJsonHelper.HttpResult res = http.get(BASE_URL + "/channels", params, null, TIMEOUT);
            List<Map<String, Object>> items = res.statusCode() == 200 ? asList(res.json().get("items")) : List.of();

            if (res.statusCode() != 200 || items.isEmpty()) {
                if (channelIdentifier.startsWith("@")) {
                    HttpJsonHelper.HttpResult searchRes = http.get(
                            BASE_URL + "/search",
                            Map.of(
                                    "part", "snippet",
                                    "q", channelIdentifier,
                                    "type", "channel",
                                    "maxResults", "1",
                                    "key", apiKey
                            ),
                            null,
                            TIMEOUT
                    );
                    List<Map<String, Object>> searchItems = searchRes.statusCode() == 200
                            ? asList(searchRes.json().get("items"))
                            : List.of();
                    if (!searchItems.isEmpty()) {
                        String cId = asString(asMap(searchItems.get(0).get("snippet")).get("channelId"));
                        if (cId != null && !cId.isEmpty()) {
                            return fetchChannel(cId);
                        }
                    }
                }
                return ProviderFetchResult.failure("not_found",
                        "Channel '" + channelIdentifier + "' not found or inaccessible.");
            }

            Map<String, Object> item = items.get(0);
            Map<String, Object> snippet = asMap(item.get("snippet"));
            Map<String, Object> statistics = asMap(item.get("statistics"));

            boolean hiddenSubs = Boolean.TRUE.equals(statistics.get("hiddenSubscriberCount"));
            Long subs = hiddenSubs ? null : parseLongOrNull(statistics.get("subscriberCount"));
            Long views = parseLongOrNull(statistics.get("viewCount"));
            Long videoCount = parseLongOrNull(statistics.get("videoCount"));

            Map<String, Object> thumbnails = asMap(snippet.get("thumbnails"));
            String thumbUrl = firstNonNull(
                    asString(asMap(thumbnails.get("high")).get("url")),
                    asString(asMap(thumbnails.get("medium")).get("url")),
                    asString(asMap(thumbnails.get("default")).get("url"))
            );

            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("views", views);
            metrics.put("subscribers", subs);
            metrics.put("video_count", videoCount);
            metrics.put("likes", null);
            metrics.put("comments", null);

            Map<String, Object> rawData = new LinkedHashMap<>();
            rawData.put("customUrl", snippet.get("customUrl"));
            rawData.put("country", snippet.get("country"));

            // Fetch up to 10 recent public uploads when uploads playlist is available
            String uploadsPlaylistId = asString(
                    asMap(asMap(item.get("contentDetails")).get("relatedPlaylists")).get("uploads")
            );
            List<Map<String, Object>> recentVideos = new ArrayList<>();
            if (uploadsPlaylistId != null && !uploadsPlaylistId.isEmpty()) {
                recentVideos = fetchRecentChannelVideos(apiKey, uploadsPlaylistId, 10);
            }
            rawData.put("recent_videos", recentVideos);

            ProviderFetchResult result = new ProviderFetchResult();
            result.setSuccess(true);
            result.setStatus("live_success");
            result.setContentId(asString(item.get("id")));
            result.setTitle(asString(snippet.get("title")));
            result.setDescription(asStringOrEmpty(snippet.get("description")));
            result.setCreator(asString(snippet.get("title")));
            result.setChannelId(asString(item.get("id")));
            result.setPublishedAt(asString(snippet.get("publishedAt")));
            result.setThumbnailUrl(thumbUrl);
            result.setMetrics(metrics);
            result.setRetrievedComments(List.of());
            result.setRawData(rawData);
            return result;
        } catch (Exception e) {
            return ProviderFetchResult.failure("api_failure", "YouTube channel API error: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object obj) {
        return obj instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> asList(Object obj) {
        return obj instanceof List<?> l ? (List<Map<String, Object>>) l : List.of();
    }

    private String asString(Object obj) {
        return obj == null ? null : String.valueOf(obj);
    }

    private String asStringOrEmpty(Object obj) {
        return obj == null ? "" : String.valueOf(obj);
    }

    private Long parseLongOrNull(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return Long.parseLong(String.valueOf(obj));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String firstNonNull(String... values) {
        for (String v : values) {
            if (v != null && !v.isEmpty()) {
                return v;
            }
        }
        return null;
    }

    private List<Map<String, Object>> fetchRecentChannelVideos(String apiKey, String uploadsPlaylistId, int maxResults) {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            HttpJsonHelper.HttpResult plRes = http.get(
                    BASE_URL + "/playlistItems",
                    Map.of(
                            "part", "contentDetails,snippet",
                            "playlistId", uploadsPlaylistId,
                            "maxResults", String.valueOf(Math.min(maxResults, 15)),
                            "key", apiKey
                    ),
                    null,
                    TIMEOUT
            );
            if (plRes.statusCode() != 200) {
                return out;
            }
            List<Map<String, Object>> plItems = asList(plRes.json().get("items"));
            List<String> videoIds = new ArrayList<>();
            for (Map<String, Object> pi : plItems) {
                String vid = asString(asMap(pi.get("contentDetails")).get("videoId"));
                if (vid != null && !vid.isEmpty()) {
                    videoIds.add(vid);
                }
            }
            if (videoIds.isEmpty()) {
                return out;
            }

            HttpJsonHelper.HttpResult vidsRes = http.get(
                    BASE_URL + "/videos",
                    Map.of(
                            "part", "snippet,statistics,contentDetails",
                            "id", String.join(",", videoIds),
                            "key", apiKey
                    ),
                    null,
                    TIMEOUT
            );
            if (vidsRes.statusCode() != 200) {
                return out;
            }
            for (Map<String, Object> v : asList(vidsRes.json().get("items"))) {
                Map<String, Object> sn = asMap(v.get("snippet"));
                Map<String, Object> st = asMap(v.get("statistics"));
                Map<String, Object> cd = asMap(v.get("contentDetails"));
                Map<String, Object> th = asMap(sn.get("thumbnails"));
                String thumb = firstNonNull(
                        asString(asMap(th.get("high")).get("url")),
                        asString(asMap(th.get("medium")).get("url")),
                        asString(asMap(th.get("default")).get("url"))
                );
                Long views = parseLongOrNull(st.get("viewCount"));
                Long likes = parseLongOrNull(st.get("likeCount"));
                Long comments = parseLongOrNull(st.get("commentCount"));
                Double er = null;
                if (views != null && views > 0 && (likes != null || comments != null)) {
                    long inter = (likes != null ? likes : 0L) + (comments != null ? comments : 0L);
                    er = Math.round(((inter / (double) views) * 100.0) * 100.0) / 100.0;
                }
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("content_id", asString(v.get("id")));
                entry.put("title", asString(sn.get("title")));
                entry.put("published_at", asString(sn.get("publishedAt")));
                entry.put("thumbnail_url", thumb);
                entry.put("duration_seconds", parseIso8601Duration(asString(cd.get("duration"))));
                entry.put("permalink", "https://www.youtube.com/watch?v=" + asString(v.get("id")));
                entry.put("views", views);
                entry.put("likes", likes);
                entry.put("comments", comments);
                entry.put("shares", null);
                entry.put("engagement_rate", er);
                out.add(entry);
            }
        } catch (Exception ignored) {
            // Best-effort secondary enrichment; channel metadata remains intact
        }
        return out;
    }
}
