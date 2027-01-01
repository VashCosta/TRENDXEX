package com.trendvex.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.model.GrokUsageLog;
import com.trendvex.backend.repository.GrokUsageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GrokClientService {

    private static final Logger log = LoggerFactory.getLogger(GrokClientService.class);
    private static final String GROQ_CHAT_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final long CACHE_TTL_MS = Duration.ofMinutes(15).toMillis();

    // Conservative cost estimates per 1K tokens
    private static final double XAI_INPUT_COST_PER_1K = 0.003;
    private static final double XAI_OUTPUT_COST_PER_1K = 0.015;
    private static final double GROQ_INPUT_COST_PER_1K = 0.0005;
    private static final double GROQ_OUTPUT_COST_PER_1K = 0.0010;

    public record GrokReasoningResult(
            boolean liveSuccess,
            String providerUsed,
            String modelUsed,
            String status,
            String statusNote,
            boolean cacheHit,
            int inputTokens,
            int outputTokens,
            double estimatedCostUsd,
            long latencyMs,
            Map<String, Object> structuredOutput
    ) {}

    private record CacheEntry(long expiresAtMs, GrokReasoningResult result) {}

    private final TrendvexProperties properties;
    private final GrokUsageRepository usageRepository;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CompletableFuture<GrokReasoningResult>> inFlight = new ConcurrentHashMap<>();

    public GrokClientService(
            TrendvexProperties properties,
            GrokUsageRepository usageRepository,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.usageRepository = usageRepository;
        this.objectMapper = objectMapper;
    }

    public String detectKeyType() {
        String key = properties.getXaiApiKey();
        if (key.isEmpty()) return "MISSING";
        if (key.startsWith("xai-")) return "XAI_NATIVE";
        if (key.startsWith("gsk_")) return "GROQ_GSK_DETECTED";
        return "UNKNOWN_FORMAT";
    }

    public boolean isConfigured() {
        return !properties.getXaiApiKey().isEmpty();
    }

    public Map<String, Object> getStatusSummary() {
        String keyType = detectKeyType();
        List<GrokUsageLog> recent = usageRepository.findTop30ByOrderByCreatedAtDesc();
        int totalIn = recent.stream().mapToInt(GrokUsageLog::getInputTokens).sum();
        int totalOut = recent.stream().mapToInt(GrokUsageLog::getOutputTokens).sum();
        double totalCost = Math.round(recent.stream().mapToDouble(GrokUsageLog::getEstimatedCostUsd).sum() * 100000.0) / 100000.0;
        long cacheHits = recent.stream().filter(GrokUsageLog::isCacheHit).count();

        String activeModel = "GROQ_GSK_DETECTED".equals(keyType)
                ? properties.getGroqModel()
                : properties.getXaiModel();

        String note = switch (keyType) {
            case "XAI_NATIVE" -> "xAI Grok API key configured for " + properties.getXaiBaseUrl() + " (" + properties.getXaiModel() + ").";
            case "GROQ_GSK_DETECTED" -> "Detected a Groq (gsk_...) API key in XAI_API_KEY. xAI Grok (grok-4.7) requires an xai-... key; live structured reasoning is transparently routed through Groq (" + properties.getGroqModel() + ").";
            case "MISSING" -> "XAI_API_KEY is not set. Deterministic evidence engine remains active.";
            default -> "Unrecognized key prefix in XAI_API_KEY. Deterministic fallback active until a valid xai- or gsk_ key is provided.";
        };

        Map<String, Object> status = new LinkedHashMap<>();
        status.put("configured", isConfigured());
        status.put("key_type", keyType);
        status.put("configured_xai_model", properties.getXaiModel());
        status.put("configured_xai_endpoint", properties.getXaiBaseUrl());
        status.put("active_model", activeModel);
        status.put("timeout_seconds", properties.getXaiTimeoutSeconds());
        status.put("max_retries", properties.getXaiMaxRetries());
        status.put("max_budget_usd", properties.getXaiMaxBudgetUsd());
        status.put("web_search_default", properties.isXaiEnableWebSearch());
        status.put("x_search_default", properties.isXaiEnableXSearch());
        status.put("recent_calls", recent.size());
        status.put("total_input_tokens", totalIn);
        status.put("total_output_tokens", totalOut);
        status.put("estimated_total_cost_usd", totalCost);
        status.put("cache_hits", cacheHits);
        status.put("cache_entries", cache.size());
        status.put("note", note);
        return status;
    }

    public GrokReasoningResult reasonWithEvidence(
            String systemPrompt,
            String userPrompt,
            Map<String, Object> jsonSchema,
            boolean enableWebSearch,
            boolean enableXSearch,
            double requestBudgetUsd
    ) {
        String key = properties.getXaiApiKey();
        String keyType = detectKeyType();
        String cacheKey = sha256(keyType + "|" + enableWebSearch + "|" + enableXSearch + "|" + systemPrompt + "|" + userPrompt);

        // 1. Check reusable TTL cache
        CacheEntry cached = cache.get(cacheKey);
        if (cached != null && cached.expiresAtMs() > System.currentTimeMillis()) {
            GrokReasoningResult cr = new GrokReasoningResult(
                    cached.result().liveSuccess(),
                    cached.result().providerUsed(),
                    cached.result().modelUsed(),
                    "CACHED",
                    "Returned from 15-minute research cache.",
                    true,
                    0,
                    0,
                    0.0,
                    0L,
                    cached.result().structuredOutput()
            );
            recordUsage(cacheKey, cr, enableWebSearch, enableXSearch);
            return cr;
        }

        // 2. Enforce budget limit (estimated max input tokens * rate)
        double effectiveBudget = Math.min(
                requestBudgetUsd > 0 ? requestBudgetUsd : properties.getXaiMaxBudgetUsd(),
                properties.getXaiMaxBudgetUsd()
        );
        double roughEstimate = ((systemPrompt.length() + userPrompt.length()) / 4000.0) * XAI_INPUT_COST_PER_1K;
        if (roughEstimate > effectiveBudget) {
            GrokReasoningResult over = new GrokReasoningResult(
                    false, "DETERMINISTIC_FALLBACK", "local-budget-guard", "BUDGET_EXCEEDED",
                    "Estimated request cost ($" + String.format("%.4f", roughEstimate) + ") exceeds configured budget ($" + effectiveBudget + ").",
                    false, 0, 0, 0.0, 0L, null
            );
            recordUsage(cacheKey, over, enableWebSearch, enableXSearch);
            return over;
        }

        if (key.isEmpty() || "UNKNOWN_FORMAT".equals(keyType)) {
            GrokReasoningResult missing = new GrokReasoningResult(
                    false, "DETERMINISTIC_FALLBACK", "local-evidence-engine", "FALLBACK",
                    "No compatible xAI/Groq API key configured; using deterministic evidence analysis.",
                    false, 0, 0, 0.0, 0L, null
            );
            recordUsage(cacheKey, missing, enableWebSearch, enableXSearch);
            return missing;
        }

        // 3. Deduplicate concurrent identical requests
        CompletableFuture<GrokReasoningResult> existing = inFlight.get(cacheKey);
        if (existing != null) {
            try {
                return existing.get();
            } catch (Exception ignored) {
                // Fall through to execute fresh
            }
        }

        CompletableFuture<GrokReasoningResult> future = new CompletableFuture<>();
        inFlight.put(cacheKey, future);
        try {
            GrokReasoningResult res = "XAI_NATIVE".equals(keyType)
                    ? invokeXaiResponses(key, systemPrompt, userPrompt, jsonSchema, enableWebSearch, enableXSearch)
                    : invokeGroqChat(key, systemPrompt, userPrompt, jsonSchema);

            if (res.liveSuccess()) {
                cache.put(cacheKey, new CacheEntry(System.currentTimeMillis() + CACHE_TTL_MS, res));
            }
            recordUsage(cacheKey, res, enableWebSearch, enableXSearch);
            future.complete(res);
            return res;
        } finally {
            inFlight.remove(cacheKey);
        }
    }

    @SuppressWarnings("unchecked")
    private GrokReasoningResult invokeXaiResponses(
            String apiKey,
            String systemPrompt,
            String userPrompt,
            Map<String, Object> jsonSchema,
            boolean enableWebSearch,
            boolean enableXSearch
    ) {
        long start = System.currentTimeMillis();
        RestClient client = buildClient();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getXaiModel());
        body.put("instructions", systemPrompt);
        body.put("input", userPrompt);
        body.put("store", false);

        List<Map<String, Object>> tools = new ArrayList<>();
        if (enableWebSearch) tools.add(Map.of("type", "web_search"));
        if (enableXSearch) tools.add(Map.of("type", "x_search"));
        if (!tools.isEmpty()) body.put("tools", tools);

        if (jsonSchema != null && !jsonSchema.isEmpty()) {
            body.put("text", Map.of("format", Map.of(
                    "type", "json_schema",
                    "name", "trendvex_intelligence",
                    "schema", jsonSchema,
                    "strict", true
            )));
        }

        int attempts = 1 + properties.getXaiMaxRetries();
        String lastErr = "Request failed";
        String lastStatus = "ERROR";

        for (int attempt = 0; attempt < attempts; attempt++) {
            try {
                String raw = client.post()
                        .uri(properties.getXaiBaseUrl())
                        .header("Authorization", "Bearer " + apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);

                Map<String, Object> json = objectMapper.readValue(raw, new TypeReference<>() {});
                String text = extractResponsesText(json);
                Map<String, Object> parsed = parseJsonObjectSafe(text);

                Map<String, Object> usage = json.get("usage") instanceof Map<?, ?> u ? (Map<String, Object>) u : Map.of();
                int inTok = asInt(usage.get("input_tokens"));
                int outTok = asInt(usage.get("output_tokens"));
                double cost = round5((inTok / 1000.0) * XAI_INPUT_COST_PER_1K + (outTok / 1000.0) * XAI_OUTPUT_COST_PER_1K);

                return new GrokReasoningResult(
                        parsed != null, "XAI_GROK", properties.getXaiModel(),
                        parsed != null ? "SUCCESS" : "FALLBACK",
                        parsed != null ? "Structured response verified from xAI Grok." : "Model response was not valid JSON.",
                        false, inTok, outTok, cost, System.currentTimeMillis() - start, parsed
                );
            } catch (Exception ex) {
                String msg = ex.getMessage() == null ? "Unknown error" : ex.getMessage();
                lastErr = msg;
                if (msg.contains("429")) {
                    lastStatus = "RATE_LIMITED";
                } else if (msg.toLowerCase().contains("timed out") || msg.toLowerCase().contains("timeout")) {
                    lastStatus = "TIMEOUT";
                }
                if (attempt + 1 < attempts) {
                    try { Thread.sleep(250L * (attempt + 1)); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
                }
            }
        }
        return new GrokReasoningResult(false, "XAI_GROK", properties.getXaiModel(), lastStatus,
                sanitizeMessage(lastErr), false, 0, 0, 0.0, System.currentTimeMillis() - start, null);
    }

    @SuppressWarnings("unchecked")
    private GrokReasoningResult invokeGroqChat(
            String apiKey,
            String systemPrompt,
            String userPrompt,
            Map<String, Object> jsonSchema
    ) {
        long start = System.currentTimeMillis();
        RestClient client = buildClient();
        String model = properties.getGroqModel();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", 0.15);
        body.put("response_format", Map.of("type", "json_object"));
        body.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt + " Return strictly valid JSON matching the requested schema."),
                Map.of("role", "user", "content", userPrompt)
        ));

        int attempts = 1 + properties.getXaiMaxRetries();
        String lastErr = "Request failed";
        String lastStatus = "ERROR";

        for (int attempt = 0; attempt < attempts; attempt++) {
            try {
                String raw = client.post()
                        .uri(GROQ_CHAT_URL)
                        .header("Authorization", "Bearer " + apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);

                Map<String, Object> json = objectMapper.readValue(raw, new TypeReference<>() {});
                String content = "";
                if (json.get("choices") instanceof List<?> choices && !choices.isEmpty()
                        && choices.get(0) instanceof Map<?, ?> c0
                        && c0.get("message") instanceof Map<?, ?> msg) {
                    content = String.valueOf(msg.get("content"));
                }
                Map<String, Object> parsed = parseJsonObjectSafe(content);

                Map<String, Object> usage = json.get("usage") instanceof Map<?, ?> u ? (Map<String, Object>) u : Map.of();
                int inTok = asInt(usage.get("prompt_tokens"));
                int outTok = asInt(usage.get("completion_tokens"));
                double cost = round5((inTok / 1000.0) * GROQ_INPUT_COST_PER_1K + (outTok / 1000.0) * GROQ_OUTPUT_COST_PER_1K);

                return new GrokReasoningResult(
                        parsed != null, "GROQ_COMPAT", model,
                        parsed != null ? "SUCCESS" : "FALLBACK",
                        parsed != null
                                ? "Structured JSON reasoning completed via Groq (" + model + ") using the provided gsk_ key."
                                : "Model response was not valid JSON.",
                        false, inTok, outTok, cost, System.currentTimeMillis() - start, parsed
                );
            } catch (Exception ex) {
                String msg = ex.getMessage() == null ? "Unknown error" : ex.getMessage();
                lastErr = msg;
                if (msg.contains("429")) {
                    lastStatus = "RATE_LIMITED";
                } else if (msg.toLowerCase().contains("timed out") || msg.toLowerCase().contains("timeout")) {
                    lastStatus = "TIMEOUT";
                }
                if (attempt + 1 < attempts) {
                    try { Thread.sleep(250L * (attempt + 1)); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
                }
            }
        }
        return new GrokReasoningResult(false, "GROQ_COMPAT", model, lastStatus,
                sanitizeMessage(lastErr), false, 0, 0, 0.0, System.currentTimeMillis() - start, null);
    }

    private RestClient buildClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeoutMs = properties.getXaiTimeoutSeconds() * 1000;
        factory.setConnectTimeout(Math.min(timeoutMs, 10_000));
        factory.setReadTimeout(timeoutMs);
        return RestClient.builder().requestFactory(factory).build();
    }

    private String extractResponsesText(Map<String, Object> json) {
        if (json.get("output_text") instanceof String s) return s;
        if (json.get("output") instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> m && m.get("content") instanceof List<?> cList) {
                    for (Object c : cList) {
                        if (c instanceof Map<?, ?> cm && cm.get("text") instanceof String t) {
                            return t;
                        }
                    }
                }
            }
        }
        return "";
    }

    private Map<String, Object> parseJsonObjectSafe(String text) {
        if (text == null || text.isBlank()) return null;
        String clean = text.trim();
        if (clean.startsWith("```")) {
            int firstNewline = clean.indexOf('\n');
            if (firstNewline > 0) clean = clean.substring(firstNewline + 1);
            if (clean.endsWith("```")) clean = clean.substring(0, clean.length() - 3);
            clean = clean.trim();
        }
        try {
            return objectMapper.readValue(clean, new TypeReference<>() {});
        } catch (Exception e) {
            return null;
        }
    }

    private void recordUsage(String hash, GrokReasoningResult res, boolean webSearch, boolean xSearch) {
        try {
            GrokUsageLog logEntry = new GrokUsageLog();
            logEntry.setId("GRK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            logEntry.setRequestHash(hash);
            logEntry.setProviderUsed(res.providerUsed());
            logEntry.setModelUsed(res.modelUsed());
            logEntry.setInputTokens(res.inputTokens());
            logEntry.setOutputTokens(res.outputTokens());
            logEntry.setEstimatedCostUsd(res.estimatedCostUsd());
            logEntry.setWebSearchEnabled(webSearch);
            logEntry.setXSearchEnabled(xSearch);
            logEntry.setCacheHit(res.cacheHit());
            logEntry.setLatencyMs(res.latencyMs());
            logEntry.setStatus(res.status());
            logEntry.setStatusNote(res.statusNote());
            logEntry.setCreatedAt(Instant.now());
            usageRepository.save(logEntry);
        } catch (Exception e) {
            log.warn("Failed to record Grok usage log: {}", e.getMessage());
        }
    }

    private String sanitizeMessage(String msg) {
        String key = properties.getXaiApiKey();
        String safe = (key != null && key.length() > 6) ? msg.replace(key, "[REDACTED]") : msg;
        return safe.length() > 260 ? safe.substring(0, 260) : safe;
    }

    private int asInt(Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }

    private double round5(double v) {
        return Math.round(v * 100000.0) / 100000.0;
    }

    private String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return String.valueOf(s.hashCode());
        }
    }
}
