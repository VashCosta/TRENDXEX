package com.trendvex.backend.service;

import com.trendvex.backend.dto.UrlDetectionResult;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class UrlDetectorService {

    private static final Set<String> BLOCKED_HOSTNAMES = Set.of(
            "localhost", "127.0.0.1", "0.0.0.0", "::1", "::",
            "metadata.google.internal", "169.254.169.254"
    );

    private static final Set<String> RESERVED_INSTAGRAM_PATHS = Set.of(
            "explore", "direct", "stories", "accounts", "about", "developer", "reels"
    );

    private static final Set<String> RESERVED_X_PATHS = Set.of(
            "home", "explore", "notifications", "messages", "settings", "i", "login", "tos", "privacy"
    );

    private static final Pattern IPV4_LITERAL = Pattern.compile("^\\d{1,3}(\\.\\d{1,3}){3}$");

    public boolean isSsrfSafe(String hostname) {
        if (hostname == null || hostname.isBlank()) {
            return false;
        }
        String hostLower = hostname.toLowerCase().trim();
        if (hostLower.startsWith("[") && hostLower.endsWith("]")) {
            hostLower = hostLower.substring(1, hostLower.length() - 1);
        }
        if (BLOCKED_HOSTNAMES.contains(hostLower)) {
            return false;
        }

        // Check raw IP literals without performing external DNS lookups
        if (IPV4_LITERAL.matcher(hostLower).matches() || hostLower.contains(":")) {
            try {
                InetAddress addr = InetAddress.getByName(hostLower);
                if (addr.isAnyLocalAddress()
                        || addr.isLoopbackAddress()
                        || addr.isLinkLocalAddress()
                        || addr.isSiteLocalAddress()
                        || addr.isMulticastAddress()) {
                    return false;
                }
                byte[] raw = addr.getAddress();
                // Block 100.64.0.0/10 (CGNAT) and 169.254.0.0/16 explicitly
                if (raw.length == 4) {
                    int b0 = raw[0] & 0xFF;
                    int b1 = raw[1] & 0xFF;
                    if (b0 == 100 && b1 >= 64 && b1 <= 127) {
                        return false;
                    }
                    if (b0 == 169 && b1 == 254) {
                        return false;
                    }
                    if (b0 == 172 && b1 >= 16 && b1 <= 31) {
                        return false;
                    }
                }
            } catch (Exception ignored) {
                return false;
            }
        }
        return true;
    }

    public UrlDetectionResult detectUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return UrlDetectionResult.invalid("URL cannot be empty.");
        }

        String urlStr = rawUrl.trim();
        if (urlStr.length() > 2048) {
            return UrlDetectionResult.invalid("URL exceeds maximum length of 2048 characters.");
        }

        if (!urlStr.startsWith("http://") && !urlStr.startsWith("https://")) {
            urlStr = "https://" + urlStr;
        }

        URI parsed;
        try {
            parsed = URI.create(urlStr);
        } catch (Exception e) {
            return UrlDetectionResult.invalid("Invalid URL structure: " + e.getMessage());
        }

        String scheme = parsed.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            return UrlDetectionResult.invalid("Only HTTP and HTTPS URLs are supported.");
        }

        String hostname = parsed.getHost();
        if (hostname == null || hostname.isBlank()) {
            return UrlDetectionResult.invalid("Invalid URL host.");
        }
        hostname = hostname.toLowerCase();

        if (!isSsrfSafe(hostname)) {
            return UrlDetectionResult.invalid("Access to local or private network addresses is forbidden.");
        }

        String rawPath = parsed.getPath() == null ? "" : parsed.getPath();
        String path = rawPath.replaceAll("/+$", "");
        List<String> pathSegments = Arrays.stream(path.split("/"))
                .filter(s -> !s.isEmpty())
                .toList();

        // 1. YouTube Detection
        if (hostname.contains("youtube.com") || hostname.contains("youtu.be")) {
            if (hostname.contains("youtu.be")) {
                if (!pathSegments.isEmpty()) {
                    String videoId = pathSegments.get(0);
                    return UrlDetectionResult.valid(
                            "youtube",
                            "video",
                            videoId,
                            "https://www.youtube.com/watch?v=" + videoId
                    );
                }
                return UrlDetectionResult.invalid("Missing YouTube video ID in short link.");
            }

            if (pathSegments.size() >= 2 && pathSegments.get(0).equalsIgnoreCase("shorts")) {
                String videoId = pathSegments.get(1);
                return UrlDetectionResult.valid(
                        "youtube",
                        "short",
                        videoId,
                        "https://www.youtube.com/shorts/" + videoId
                );
            }

            if (pathSegments.contains("watch") || path.startsWith("/watch")) {
                String videoId = extractQueryParam(parsed.getRawQuery(), "v");
                if (videoId != null && !videoId.isEmpty()) {
                    return UrlDetectionResult.valid(
                            "youtube",
                            "video",
                            videoId,
                            "https://www.youtube.com/watch?v=" + videoId
                    );
                }
                return UrlDetectionResult.invalid("Missing 'v' parameter in YouTube watch link.");
            }

            if (!pathSegments.isEmpty()) {
                String firstSeg = pathSegments.get(0);
                if (firstSeg.startsWith("@")) {
                    return UrlDetectionResult.valid(
                            "youtube",
                            "channel",
                            firstSeg,
                            "https://www.youtube.com/" + firstSeg
                    );
                }
                if (firstSeg.equalsIgnoreCase("channel") && pathSegments.size() >= 2) {
                    String channelId = pathSegments.get(1);
                    return UrlDetectionResult.valid(
                            "youtube",
                            "channel",
                            channelId,
                            "https://www.youtube.com/channel/" + channelId
                    );
                }
                if ((firstSeg.equalsIgnoreCase("c") || firstSeg.equalsIgnoreCase("user")) && pathSegments.size() >= 2) {
                    String channelName = pathSegments.get(1);
                    return UrlDetectionResult.valid(
                            "youtube",
                            "channel",
                            channelName,
                            "https://www.youtube.com/c/" + channelName
                    );
                }
            }

            return UrlDetectionResult.invalid(
                    "Recognized YouTube domain, but unable to identify a supported video, Short, or channel format."
            );
        }

        // 2. Instagram Detection
        if (hostname.contains("instagram.com")) {
            if (pathSegments.size() >= 2
                    && (pathSegments.get(0).equalsIgnoreCase("reel") || pathSegments.get(0).equalsIgnoreCase("reels"))) {
                String reelId = pathSegments.get(1);
                return UrlDetectionResult.valid(
                        "instagram",
                        "reel",
                        reelId,
                        "https://www.instagram.com/reel/" + reelId + "/"
                );
            }

            if (pathSegments.size() >= 2 && pathSegments.get(0).equalsIgnoreCase("p")) {
                String postId = pathSegments.get(1);
                return UrlDetectionResult.valid(
                        "instagram",
                        "post",
                        postId,
                        "https://www.instagram.com/p/" + postId + "/"
                );
            }

            if (pathSegments.size() == 1 && !RESERVED_INSTAGRAM_PATHS.contains(pathSegments.get(0).toLowerCase())) {
                String username = pathSegments.get(0);
                return UrlDetectionResult.valid(
                        "instagram",
                        "profile",
                        username,
                        "https://www.instagram.com/" + username + "/"
                );
            }

            return UrlDetectionResult.invalid(
                    "Recognized Instagram domain, but unable to identify a supported post (/p/), Reel (/reel/), or profile link."
            );
        }

        // 3. X (Twitter) Detection
        if (hostname.contains("twitter.com") || hostname.contains("x.com")) {
            if (pathSegments.size() >= 3 && pathSegments.get(1).equalsIgnoreCase("status")) {
                String username = pathSegments.get(0);
                String postId = pathSegments.get(2);
                return UrlDetectionResult.valid(
                        "x",
                        "post",
                        postId,
                        "https://x.com/" + username + "/status/" + postId
                );
            }

            if (pathSegments.size() == 1 && !RESERVED_X_PATHS.contains(pathSegments.get(0).toLowerCase())) {
                String username = pathSegments.get(0);
                return UrlDetectionResult.valid(
                        "x",
                        "profile",
                        username,
                        "https://x.com/" + username
                );
            }

            return UrlDetectionResult.invalid(
                    "Recognized X (Twitter) domain, but unable to identify a supported post (/username/status/ID) or profile link."
            );
        }

        return UrlDetectionResult.invalid(
                "Unsupported platform. TRENDVEX currently supports YouTube, Instagram, and X (Twitter) URLs."
        );
    }

    private String extractQueryParam(String rawQuery, String key) {
        if (rawQuery == null || rawQuery.isEmpty()) {
            return null;
        }
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            String k = idx > 0 ? pair.substring(0, idx) : pair;
            if (URLDecoder.decode(k, StandardCharsets.UTF_8).equals(key)) {
                return idx > 0 ? URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8) : "";
            }
        }
        return null;
    }
}
