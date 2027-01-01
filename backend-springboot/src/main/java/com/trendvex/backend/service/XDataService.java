package com.trendvex.backend.service;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.dto.ProviderFetchResult;
import com.trendvex.backend.provider.PaidXApiProvider;
import com.trendvex.backend.provider.PublicMetadataProvider;
import com.trendvex.backend.provider.XDataProvider;
import com.trendvex.backend.provider.XProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Orchestrates X data retrieval through the interchangeable XDataProvider interface.
 * Default mode: X_RETRIEVAL_MODE=PUBLIC_METADATA_ONLY (zero-cost PublicMetadataProvider, NEVER calls paid X API v2).
 * Optional paid mode: X_RETRIEVAL_MODE=PAID_X_API (PaidXApiProvider with credit cooldown, dedup, and rate limiting).
 */
@Service
public class XDataService {

    private static final Logger log = LoggerFactory.getLogger(XDataService.class);
    private static final long CACHE_TTL_MS = Duration.ofMinutes(5).toMillis();
    private static final long CREDIT_COOLDOWN_MS = Duration.ofMinutes(10).toMillis();
    private static final int MAX_REQUESTS_PER_MINUTE = 25;
    private static final int MAX_USAGE_LOGS = 50;

    private record CacheEntry(long expiresAtMs, ProviderFetchResult result) {}

    public record UsageLogEntry(
            String timestamp,
            String operation,
            String targetKey,
            String providerMode,
            String outcomeStatus,
            boolean cacheHit,
            long latencyMs,
            String creditState
    ) {}

    private final TrendvexProperties properties;
    private final XProvider xProvider;
    private final PublicMetadataProvider publicMetadataProvider;
    private final PaidXApiProvider paidXApiProvider;

    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CompletableFuture<ProviderFetchResult>> inFlight = new ConcurrentHashMap<>();
    private final Deque<UsageLogEntry> usageLogs = new ArrayDeque<>();
    private final Deque<Long> minuteRequestTimestamps = new ArrayDeque<>();

    private final AtomicLong creditCooldownUntilMs = new AtomicLong(0);
    private final AtomicInteger rateLimitRemaining = new AtomicInteger(-1);
    private final AtomicLong rateLimitResetEpochSec = new AtomicLong(0);
    private volatile String lastCreditError = null;

    @Autowired
    public XDataService(
            TrendvexProperties properties,
            XProvider xProvider,
            PublicMetadataProvider publicMetadataProvider,
            PaidXApiProvider paidXApiProvider
    ) {
        this.properties = properties;
        this.xProvider = xProvider;
        this.publicMetadataProvider = publicMetadataProvider;
        this.paidXApiProvider = paidXApiProvider;
    }

    public String getRetrievalMode() {
        String raw = properties.getXRetrievalMode();
        if ("PAID_X_API".equalsIgnoreCase(raw) || "X_API_V2".equalsIgnoreCase(raw)) {
            return PaidXApiProvider.MODE;
        }
        return PublicMetadataProvider.MODE;
    }

    public boolean isBillableXAllowed() {
        if (!properties.isXApiEnabled()) {
            return false;
        }
        String accessMode = properties.getXApiAccessMode() == null ? "UNKNOWN" : properties.getXApiAccessMode().trim().toUpperCase();
        if ("LEGACY_FREE_VERIFIED".equals(accessMode)) {
            return true;
        }
        if ("PAY_PER_USE_AUTHORIZED".equals(accessMode)) {
            return properties.isXApiAllowBillableReads() && properties.getXApiMonthlyBudgetUsd() > 0.0;
        }
        // Default UNKNOWN access mode strictly blocks potentially billable reads
        return false;
    }

    public boolean isPaidApiMode() {
        return PaidXApiProvider.MODE.equals(getRetrievalMode()) && isBillableXAllowed();
    }

    public boolean isConfigured() {
        return activeProvider().isAvailable();
    }

    public XDataProvider activeProvider() {
        return isPaidApiMode() ? paidXApiProvider : publicMetadataProvider;
    }

    public ProviderFetchResult fetchPost(String postId, String canonicalUrl) {
        String mode = getRetrievalMode();
        String key = mode + ":POST:" + postId;
        return executeManaged("fetchPost", key, mode, () -> {
            if (!isPaidApiMode()) {
                return publicMetadataProvider.fetchPost(postId, canonicalUrl);
            }
            boolean skipPaid = shouldSkipPaidApi();
            ProviderFetchResult res = xProvider.fetchPostManaged(postId, canonicalUrl, skipPaid);
            updateApiStateFromResult(res);
            return res;
        });
    }

    public ProviderFetchResult fetchProfile(String username) {
        String clean = username == null ? "" : username.trim().replaceFirst("^@", "");
        String mode = getRetrievalMode();
        String key = mode + ":PROFILE:" + clean.toLowerCase();
        return executeManaged("fetchProfile", key, mode, () -> {
            if (!isPaidApiMode()) {
                return publicMetadataProvider.fetchProfile(clean);
            }
            boolean skipPaid = shouldSkipPaidApi();
            ProviderFetchResult res = xProvider.fetchProfileManaged(clean, skipPaid);
            updateApiStateFromResult(res);
            return res;
        });
    }

    public boolean shouldSkipPaidApi() {
        if (!isPaidApiMode()) {
            return true;
        }
        long now = System.currentTimeMillis();
        if (creditCooldownUntilMs.get() > now) {
            return true;
        }
        int remaining = rateLimitRemaining.get();
        long resetMs = rateLimitResetEpochSec.get() * 1000L;
        if (remaining == 0 && resetMs > now) {
            return true;
        }
        return !allowLocalMinuteQuota(now);
    }

    private synchronized boolean allowLocalMinuteQuota(long nowMs) {
        long cutoff = nowMs - 60_000L;
        while (!minuteRequestTimestamps.isEmpty() && minuteRequestTimestamps.peekFirst() < cutoff) {
            minuteRequestTimestamps.pollFirst();
        }
        if (minuteRequestTimestamps.size() >= MAX_REQUESTS_PER_MINUTE) {
            return false;
        }
        minuteRequestTimestamps.addLast(nowMs);
        return true;
    }

    private ProviderFetchResult executeManaged(
            String operation,
            String key,
            String providerMode,
            java.util.function.Supplier<ProviderFetchResult> loader
    ) {
        long start = System.currentTimeMillis();

        CacheEntry cached = cache.get(key);
        if (cached != null && cached.expiresAtMs() > start) {
            recordUsage(operation, key, providerMode, cached.result().getStatus(), true, 0L);
            return cached.result();
        }

        CompletableFuture<ProviderFetchResult> existing = inFlight.get(key);
        if (existing != null) {
            try {
                ProviderFetchResult deduped = existing.get();
                recordUsage(operation, key, providerMode, deduped.getStatus(), true, System.currentTimeMillis() - start);
                return deduped;
            } catch (Exception ignored) {
                // Fall through to execute fresh
            }
        }

        CompletableFuture<ProviderFetchResult> future = new CompletableFuture<>();
        inFlight.put(key, future);
        try {
            ProviderFetchResult res = loader.get();
            if (res != null && ("live_success".equalsIgnoreCase(res.getStatus()) || "public_oembed".equalsIgnoreCase(res.getStatus()))) {
                cache.put(key, new CacheEntry(System.currentTimeMillis() + CACHE_TTL_MS, res));
            }
            recordUsage(operation, key, providerMode, res != null ? res.getStatus() : "null", false, System.currentTimeMillis() - start);
            future.complete(res);
            return res;
        } catch (Exception ex) {
            ProviderFetchResult fail = ProviderFetchResult.failure("api_failure", "X lookup failed: " + ex.getMessage());
            recordUsage(operation, key, providerMode, "api_failure", false, System.currentTimeMillis() - start);
            future.complete(fail);
            return fail;
        } finally {
            inFlight.remove(key);
        }
    }

    private void updateApiStateFromResult(ProviderFetchResult res) {
        if (res == null) return;
        Map<String, Object> raw = res.getRawData();
        if (raw != null) {
            if (raw.get("x_rate_limit_remaining") instanceof Number rem) {
                rateLimitRemaining.set(rem.intValue());
            }
            if (raw.get("x_rate_limit_reset") instanceof Number rst) {
                rateLimitResetEpochSec.set(rst.longValue());
            }
            Object creditCode = raw.get("x_api_http_status");
            if (creditCode instanceof Number n && n.intValue() == 402) {
                creditCooldownUntilMs.set(System.currentTimeMillis() + CREDIT_COOLDOWN_MS);
                lastCreditError = "X API returned 402 Payment Required (credits depleted).";
                log.warn("X API credit cooldown activated for 10m to prevent repeated 402 calls.");
            } else if ("live_success".equalsIgnoreCase(res.getStatus())) {
                creditCooldownUntilMs.set(0);
                lastCreditError = null;
            }
        }
    }

    public void resetStateForTesting() {
        cache.clear();
        creditCooldownUntilMs.set(0);
        rateLimitRemaining.set(-1);
        rateLimitResetEpochSec.set(0);
        lastCreditError = null;
        synchronized (this) {
            usageLogs.clear();
            minuteRequestTimestamps.clear();
        }
    }

    public Map<String, Object> getOperationalStatus() {
        long now = System.currentTimeMillis();
        boolean inCooldown = creditCooldownUntilMs.get() > now;
        String mode = getRetrievalMode();
        boolean billableAllowed = isBillableXAllowed();
        String accessMode = properties.getXApiAccessMode() == null ? "UNKNOWN" : properties.getXApiAccessMode().trim().toUpperCase();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("x_api_enabled", properties.isXApiEnabled());
        out.put("x_api_access_mode", accessMode);
        out.put("x_api_allow_billable_reads", properties.isXApiAllowBillableReads());
        out.put("x_api_monthly_budget_usd", properties.getXApiMonthlyBudgetUsd());
        out.put("billable_reads_permitted", billableAllowed);
        out.put("x_retrieval_mode", mode);
        out.put("active_provider", activeProvider().getClass().getSimpleName());
        out.put("paid_api_enabled", isPaidApiMode());
        out.put("data_source_label", isPaidApiMode() ? "X_API_V2" : "PUBLIC_METADATA");
        out.put("bearer_configured", xProvider.isConfigured());
        out.put("credit_cooldown_active", inCooldown);
        out.put("credit_cooldown_until", inCooldown ? Instant.ofEpochMilli(creditCooldownUntilMs.get()).toString() : null);
        out.put("last_credit_error", lastCreditError);
        out.put("rate_limit_remaining", rateLimitRemaining.get() >= 0 ? rateLimitRemaining.get() : null);
        out.put("rate_limit_reset", rateLimitResetEpochSec.get() > 0 ? Instant.ofEpochSecond(rateLimitResetEpochSec.get()).toString() : null);
        out.put("cache_entries", cache.size());
        synchronized (this) {
            out.put("recent_requests", new ArrayList<>(usageLogs));
        }
        return out;
    }

    private synchronized void recordUsage(
            String op, String targetKey, String providerMode, String outcomeStatus, boolean cacheHit, long latencyMs
    ) {
        String creditState = !isPaidApiMode()
                ? "ZERO_COST_MODE"
                : (creditCooldownUntilMs.get() > System.currentTimeMillis() ? "COOLDOWN_402" : "READY");
        usageLogs.addFirst(new UsageLogEntry(
                Instant.now().toString(), op, targetKey, providerMode, outcomeStatus, cacheHit, latencyMs, creditState
        ));
        while (usageLogs.size() > MAX_USAGE_LOGS) {
            usageLogs.removeLast();
        }
    }
}
