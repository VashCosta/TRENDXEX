package com.trendvex.backend.service;

import com.trendvex.backend.dto.AnalyticsResponse;
import com.trendvex.backend.dto.DashboardResponse;
import com.trendvex.backend.dto.PlatformStatus;
import com.trendvex.backend.dto.SocialAccountResponse;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.SocialAccount;
import com.trendvex.backend.repository.SocialAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardService.class);

    private final AnalysisService analysisService;
    private final SocialAccountRepository socialAccountRepository;

    public DashboardService(
            AnalysisService analysisService,
            SocialAccountRepository socialAccountRepository
    ) {
        this.analysisService = analysisService;
        this.socialAccountRepository = socialAccountRepository;
    }

    public DashboardResponse getOverview(String platformFilter, String dateRange) {
        List<Map<String, Object>> filtered = filterAnalyses(
                analysisService.listAnalyses(100), platformFilter, dateRange
        );

        AggregatedTotals totals = aggregate(filtered);

        Map<String, Map<String, Object>> perPlatform = new LinkedHashMap<>();
        for (Map<String, Object> rec : filtered) {
            String plat = String.valueOf(rec.getOrDefault("platform", "unknown"));
            Map<String, Object> entry = perPlatform.computeIfAbsent(plat, k -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("platform", k);
                m.put("count", 0);
                m.put("views", 0L);
                m.put("engagements", 0L);
                return m;
            });
            entry.put("count", ((Number) entry.get("count")).intValue() + 1);
            Map<String, Object> metrics = asMap(rec.get("metrics"));
            Long views = toLong(metrics.get("views"));
            if (views != null) {
                entry.put("views", ((Number) entry.get("views")).longValue() + views);
            }
            long eng = extractInteractions(metrics);
            entry.put("engagements", ((Number) entry.get("engagements")).longValue() + eng);
        }

        List<Map<String, Object>> topContent = filtered.stream()
                .sorted(Comparator.comparingLong(
                        (Map<String, Object> r) -> Optional.ofNullable(toLong(asMap(r.get("metrics")).get("views"))).orElse(-1L)
                ).reversed())
                .limit(5)
                .toList();

        Map<String, Object> primaryRec = null;
        for (Map<String, Object> rec : topContent) {
            Object recsObj = rec.get("recommendations");
            if (recsObj instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?, ?> first) {
                primaryRec = toStringMap(first);
                break;
            }
        }

        DashboardResponse res = new DashboardResponse();
        res.setTotalFollowers(totals.totalFollowers);
        res.setTotalViews(totals.totalViews);
        res.setTotalEngagements(totals.totalEngagements);
        res.setEngagementRate(totals.avgEngagementRate);
        res.setRecordCount(filtered.size());
        res.setHasDemoRecords(totals.hasDemo);
        res.setLastSyncedAt(totals.lastSyncedAt);
        res.setPlatformBreakdown(new ArrayList<>(perPlatform.values()));
        res.setTopContent(topContent);
        res.setIntegrations(getIntegrationStatuses());
        res.setPrimaryRecommendation(primaryRec);
        return res;
    }

    public AnalyticsResponse getPlatformAnalytics(String platform) {
        String cleanPlatform = platform.trim().toLowerCase(Locale.ROOT);
        if ("instagram".equals(cleanPlatform)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Instagram analytics are currently disabled. Active platforms are YouTube and X.");
        }
        PlatformStatus platformStatus = analysisService.getPlatformStatuses().stream()
                .filter(p -> cleanPlatform.equals(p.getPlatform()))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unsupported platform: " + platform));

        List<Map<String, Object>> scoped = analysisService.listAnalyses(100).stream()
                .filter(rec -> cleanPlatform.equals(String.valueOf(rec.get("platform"))))
                .toList();

        AggregatedTotals totals = aggregate(scoped);

        String availabilityNote = switch (cleanPlatform) {
            case "youtube" -> platformStatus.isConfigured()
                    ? "Shows public YouTube views, likes, comments, and subscriber counts."
                    : "Showing sample YouTube posts for preview.";
            case "x" -> platformStatus.isConfigured()
                    ? "Shows publicly available X post details, text, tags, and writing insights."
                    : "Showing sample X posts for preview.";
            default -> "";
        };

        AnalyticsResponse res = new AnalyticsResponse();
        res.setPlatform(cleanPlatform);
        res.setConfigured(platformStatus.isConfigured());
        res.setAuthMode(platformStatus.getStatusMessage());
        res.setDataAvailabilityNote(availabilityNote);
        res.setRecordCount(scoped.size());
        res.setHasDemoRecords(totals.hasDemo);
        res.setTotalFollowers(totals.totalFollowers);
        res.setTotalViews(totals.totalViews);
        res.setTotalEngagements(totals.totalEngagements);
        res.setAvgEngagementRate(totals.avgEngagementRate);
        res.setLastSyncedAt(totals.lastSyncedAt);
        res.setRecords(scoped);
        return res;
    }

    public List<Map<String, Object>> getContentPerformance(String platformFilter, String search, String sortBy) {
        List<Map<String, Object>> filtered = filterAnalyses(
                analysisService.listAnalyses(100), platformFilter, "all"
        );

        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        if (!q.isEmpty()) {
            filtered = filtered.stream().filter(item -> {
                String title = String.valueOf(item.getOrDefault("title", "")).toLowerCase(Locale.ROOT);
                String creator = String.valueOf(item.getOrDefault("creator", "")).toLowerCase(Locale.ROOT);
                String url = String.valueOf(item.getOrDefault("normalized_url", "")).toLowerCase(Locale.ROOT);
                return title.contains(q) || creator.contains(q) || url.contains(q);
            }).toList();
        }

        Comparator<Map<String, Object>> cmp = switch (sortBy == null ? "latest" : sortBy.toLowerCase(Locale.ROOT)) {
            case "views" -> Comparator.comparingLong(
                    (Map<String, Object> r) -> Optional.ofNullable(toLong(asMap(r.get("metrics")).get("views"))).orElse(-1L)
            ).reversed();
            case "engagement" -> Comparator.comparingDouble(
                    (Map<String, Object> r) -> Optional.ofNullable(toDouble(asMap(r.get("metrics")).get("engagement_rate"))).orElse(-1.0)
            ).reversed();
            case "likes" -> Comparator.comparingLong(
                    (Map<String, Object> r) -> Optional.ofNullable(toLong(asMap(r.get("metrics")).get("likes"))).orElse(-1L)
            ).reversed();
            default -> Comparator.comparing(
                    (Map<String, Object> r) -> String.valueOf(r.getOrDefault("created_at", ""))
            ).reversed();
        };

        return filtered.stream().sorted(cmp).toList();
    }

    public List<SocialAccountResponse> getIntegrationStatuses() {
        List<PlatformStatus> statuses = analysisService.getPlatformStatuses();
        List<SocialAccountResponse> responses = new ArrayList<>();

        for (PlatformStatus p : statuses) {
            Optional<SocialAccount> saved = socialAccountRepository.findById(p.getPlatform());
            SocialAccountResponse dto = new SocialAccountResponse();
            dto.setPlatform(p.getPlatform());
            dto.setDisplayName(p.getDisplayName());
            dto.setConfigured(p.isConfigured());
            dto.setStatus(p.isConfigured() ? "connected" : "disconnected");
            dto.setSupportedContentTypes(p.getSupportedContentTypes());
            dto.setRequiredPermissions(p.getRequiredPermissions());
            dto.setAccountHandle(saved.map(SocialAccount::getAccountHandle).orElse(null));
            dto.setLastSyncedAt(saved.map(SocialAccount::getLastSyncedAt).map(Instant::toString).orElse(null));
            dto.setMessage(p.isConfigured()
                    ? "Backend environment credentials verified."
                    : "Credentials missing in backend environment.");
            responses.add(dto);
        }
        return responses;
    }

    public SocialAccountResponse verifyAndConnectIntegration(String platform, String accountHandle) {
        String cleanPlatform = platform.trim().toLowerCase(Locale.ROOT);
        if ("instagram".equals(cleanPlatform)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Instagram integration is currently disabled. Active platforms are YouTube and X.");
        }
        PlatformStatus status = analysisService.getPlatformStatuses().stream()
                .filter(p -> cleanPlatform.equals(p.getPlatform()))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unsupported integration platform: " + platform));

        Instant now = Instant.now();
        SocialAccount entity = socialAccountRepository.findById(cleanPlatform).orElseGet(SocialAccount::new);
        entity.setPlatform(cleanPlatform);
        entity.setDisplayName(status.getDisplayName());
        if (accountHandle != null && !accountHandle.isBlank()) {
            entity.setAccountHandle(accountHandle.trim());
        }
        entity.setConnectionStatus(status.isConfigured() ? "connected" : "credentials_missing");
        entity.setPermissionScope(status.getRequiredPermissions());
        entity.setLastSyncedAt(now);
        socialAccountRepository.save(entity);

        log.info("Integration check executed for platform={} configured={}", cleanPlatform, status.isConfigured());

        SocialAccountResponse res = new SocialAccountResponse();
        res.setPlatform(cleanPlatform);
        res.setDisplayName(status.getDisplayName());
        res.setConfigured(status.isConfigured());
        res.setStatus(entity.getConnectionStatus());
        res.setAccountHandle(entity.getAccountHandle());
        res.setSupportedContentTypes(status.getSupportedContentTypes());
        res.setRequiredPermissions(status.getRequiredPermissions());
        res.setLastSyncedAt(now.toString());
        res.setMessage(status.isConfigured()
                ? status.getDisplayName() + " verified via server-side environment credentials."
                : status.getDisplayName() + " cannot connect: configure backend environment variables first.");
        return res;
    }

    private List<Map<String, Object>> filterAnalyses(
            List<Map<String, Object>> records,
            String platformFilter,
            String dateRange
    ) {
        Instant cutoff = null;
        if (dateRange != null && !dateRange.equalsIgnoreCase("all")) {
            long days = switch (dateRange.toLowerCase(Locale.ROOT)) {
                case "7d" -> 7;
                case "14d" -> 14;
                case "30d" -> 30;
                case "90d" -> 90;
                default -> -1;
            };
            if (days > 0) {
                cutoff = Instant.now().minus(days, ChronoUnit.DAYS);
            }
        }

        final Instant effectiveCutoff = cutoff;
        String cleanPlat = platformFilter == null ? "all" : platformFilter.trim().toLowerCase(Locale.ROOT);

        return records.stream().filter(rec -> {
            if (!"all".equals(cleanPlat) && !cleanPlat.equals(String.valueOf(rec.get("platform")))) {
                return false;
            }
            if (effectiveCutoff != null) {
                try {
                    Instant created = Instant.parse(String.valueOf(rec.get("created_at")));
                    if (created.isBefore(effectiveCutoff)) {
                        return false;
                    }
                } catch (Exception ignored) {
                }
            }
            return true;
        }).toList();
    }

    private AggregatedTotals aggregate(List<Map<String, Object>> records) {
        AggregatedTotals totals = new AggregatedTotals();
        long followerSum = 0L;
        boolean hasFollowers = false;
        long viewSum = 0L;
        boolean hasViews = false;
        long engSum = 0L;
        boolean hasEng = false;
        double rateSum = 0.0;
        int rateCount = 0;
        String latestTs = null;

        for (Map<String, Object> rec : records) {
            if (Boolean.TRUE.equals(rec.get("is_demo"))) {
                totals.hasDemo = true;
            }
            String created = rec.get("created_at") != null ? String.valueOf(rec.get("created_at")) : null;
            if (created != null && (latestTs == null || created.compareTo(latestTs) > 0)) {
                latestTs = created;
            }
            Map<String, Object> metrics = asMap(rec.get("metrics"));
            Long f = Optional.ofNullable(toLong(metrics.get("followers_or_subscribers")))
                    .orElse(toLong(metrics.get("subscribers")));
            if (f != null) {
                followerSum += f;
                hasFollowers = true;
            }
            Long v = toLong(metrics.get("views"));
            if (v != null) {
                viewSum += v;
                hasViews = true;
            }
            Long l = toLong(metrics.get("likes"));
            Long c = toLong(metrics.get("comments"));
            Long s = Optional.ofNullable(toLong(metrics.get("shares"))).orElse(toLong(metrics.get("reposts")));
            if (l != null || c != null || s != null) {
                engSum += (l != null ? l : 0L) + (c != null ? c : 0L) + (s != null ? s : 0L);
                hasEng = true;
            }
            Double rate = toDouble(metrics.get("engagement_rate"));
            if (rate != null) {
                rateSum += rate;
                rateCount++;
            }
        }

        totals.totalFollowers = hasFollowers ? followerSum : null;
        totals.totalViews = hasViews ? viewSum : null;
        totals.totalEngagements = hasEng ? engSum : null;
        totals.avgEngagementRate = rateCount > 0 ? Math.round((rateSum / rateCount) * 100.0) / 100.0 : null;
        totals.lastSyncedAt = latestTs;
        return totals;
    }

    private long extractInteractions(Map<String, Object> metrics) {
        long l = Optional.ofNullable(toLong(metrics.get("likes"))).orElse(0L);
        long c = Optional.ofNullable(toLong(metrics.get("comments"))).orElse(0L);
        long s = Optional.ofNullable(toLong(metrics.get("shares")))
                .orElse(Optional.ofNullable(toLong(metrics.get("reposts"))).orElse(0L));
        return l + c + s;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object obj) {
        return obj instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private Map<String, Object> toStringMap(Map<?, ?> raw) {
        Map<String, Object> out = new LinkedHashMap<>();
        raw.forEach((k, v) -> out.put(String.valueOf(k), v));
        return out;
    }

    private Long toLong(Object val) {
        if (val instanceof Number n) return n.longValue();
        if (val instanceof String s) {
            try { return Long.parseLong(s.trim()); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private Double toDouble(Object val) {
        if (val instanceof Number n) return n.doubleValue();
        if (val instanceof String s) {
            try { return Double.parseDouble(s.trim()); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private static class AggregatedTotals {
        Long totalFollowers;
        Long totalViews;
        Long totalEngagements;
        Double avgEngagementRate;
        boolean hasDemo;
        String lastSyncedAt;
    }
}
