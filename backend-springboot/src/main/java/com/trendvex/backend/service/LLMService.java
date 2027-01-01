package com.trendvex.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.provider.HttpJsonHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LLMService {

    private static final Logger log = LoggerFactory.getLogger(LLMService.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(18);

    private final TrendvexProperties properties;
    private final HttpJsonHelper http;
    private final ObjectMapper objectMapper;
    private final GrokClientService grokClientService;

    public LLMService(
            TrendvexProperties properties,
            HttpJsonHelper http,
            ObjectMapper objectMapper,
            GrokClientService grokClientService
    ) {
        this.properties = properties;
        this.http = http;
        this.objectMapper = objectMapper;
        this.grokClientService = grokClientService;
    }

    public boolean isConfigured() {
        return properties.getOpenaiApiKey().length() > 10
                || properties.getGeminiApiKey().length() > 10
                || grokClientService.isConfigured();
    }

    /**
     * Generates a human-friendly content draft using the unified multi-model chain
     * (OpenAI -> Grok/xAI/Groq-compat -> Gemini) without exposing provider details to the UI.
     */
    public Map<String, Object> generateHumanContentDraft(Map<String, Object> req) {
        String platform = str(req.get("platform")).isEmpty() ? "youtube" : str(req.get("platform"));
        String platformLabel = "x".equalsIgnoreCase(platform) || "twitter".equalsIgnoreCase(platform)
                ? "X"
                : "YouTube";
        String format = str(req.get("format")).isEmpty() ? "video" : str(req.get("format"));
        String topic = str(req.get("topic")).isEmpty() ? "How to grow your audience consistently" : str(req.get("topic"));
        String audience = str(req.get("targetAudience")).isEmpty() ? "creators and everyday learners" : str(req.get("targetAudience"));
        String objective = str(req.get("objective")).isEmpty() ? "engagement" : str(req.get("objective"));
        String tone = str(req.get("tone")).isEmpty() ? "educational" : str(req.get("tone"));

        String systemPrompt = """
                You are a warm, practical social media writer for TRENDVEX.
                Write in natural, crisp, everyday English that real people enjoy reading and immediately understand.
                Rules:
                - Avoid buzzwords, marketing jargon, robotic phrasing, and snake_case labels.
                - Never mention any AI model, API, tool name, or provider.
                - Never invent statistics or guarantee virality.
                - Tailor the pacing, length, and formatting specifically to the requested platform and format.
                - Output strictly a valid JSON object with exact keys:
                  "title" (short punchy title),
                  "hook" (clear attention-grabbing opening line for the first 2 seconds),
                  "caption" (ready-to-post body with clean line breaks and practical value),
                  "hashtags" (array of 4 to 6 relevant hashtags starting with #),
                  "callToAction" (natural, friendly prompt inviting a comment, save, or reply),
                  "recommendedTime" (practical posting window tip in plain English),
                  "audioOrVisualDirection" (simple filming/layout suggestion anyone can follow).
                """;

        String userPrompt = String.format(
                """
                Write a ready-to-publish %s %s draft:
                - Topic: %s
                - Target audience: %s
                - Main goal: %s
                - Tone of voice: %s
                """,
                platformLabel, format, topic, audience, objective, tone
        );

        Map<String, Object> aiResult = runUnifiedJsonObject(systemPrompt, userPrompt);
        Map<String, Object> out = new LinkedHashMap<>();
        if (aiResult != null && !str(aiResult.get("caption")).isEmpty()) {
            out.put("title", str(aiResult.get("title")).isEmpty() ? topic : str(aiResult.get("title")));
            out.put("hook", str(aiResult.get("hook")).isEmpty()
                    ? "Here is a simpler way to approach " + topic.toLowerCase() + "."
                    : str(aiResult.get("hook")));
            out.put("caption", str(aiResult.get("caption")));
            out.put("hashtags", sanitizeHashtags(aiResult.get("hashtags"), platformLabel, topic));
            out.put("callToAction", str(aiResult.get("callToAction")).isEmpty()
                    ? "Let me know which point you want to try first in the replies."
                    : str(aiResult.get("callToAction")));
            out.put("recommendedTime", str(aiResult.get("recommendedTime")).isEmpty()
                    ? "Late morning or early evening in your audience's main time zone"
                    : str(aiResult.get("recommendedTime")));
            out.put("audioOrVisualDirection", str(aiResult.get("audioOrVisualDirection")).isEmpty()
                    ? "Open with one clear sentence on screen and keep lighting bright and uncluttered."
                    : str(aiResult.get("audioOrVisualDirection")));
            out.put("qualityLabel", "Smart Draft Ready");
            out.put("generatedAt", Instant.now().toString());
            return out;
        }

        // Clean human-language deterministic fallback
        out.put("title", topic + " — Practical Breakdown");
        out.put("hook", "Most people overcomplicate " + topic.toLowerCase() + ". Here is the plain-English version.");
        out.put("caption",
                "If you want better results with " + topic.toLowerCase() + " for " + audience + ", start with three small habits:\n\n"
                        + "1. Lead with one specific promise in your opening line so readers immediately know why it matters.\n"
                        + "2. Show a concrete before-and-after example instead of repeating general advice.\n"
                        + "3. End with one easy question that invites people to share their own experience.\n\n"
                        + "Keep the language conversational, test one change per week, and watch which posts earn real saves and replies.");
        out.put("hashtags", sanitizeHashtags(null, platformLabel, topic));
        out.put("callToAction", "Which of these three steps would make the biggest difference for your next " + format + "?");
        out.put("recommendedTime", "Weekdays between 11:00 AM and 1:00 PM or 6:00 PM and 8:00 PM in your audience's local time");
        out.put("audioOrVisualDirection", "Pair a clean opening headline card with concise captions and natural pacing.");
        out.put("qualityLabel", "Structured Draft Ready");
        out.put("generatedAt", Instant.now().toString());
        return out;
    }

    /**
     * Generates a human-friendly insights summary & action plan using the unified multi-model chain.
     */
    public Map<String, Object> generateHumanInsightsBundle(Map<String, Object> req) {
        String dateRange = str(req.get("dateRange")).isEmpty() ? "30d" : str(req.get("dateRange"));
        String platform = str(req.get("platform")).isEmpty() ? "all" : str(req.get("platform"));
        String systemPrompt = """
                You are a friendly social media coach for TRENDVEX.
                Explain performance clearly in plain, everyday English — zero technical jargon, zero fake numbers, and zero mention of any AI model, API, or provider.
                Output strictly a valid JSON object with keys:
                  "performanceSummary" (2-3 warm, clear sentences),
                  "observations" (array of { "title", "description", "dataEvidence", "impactLevel" ("high"|"medium"|"low") }),
                  "experiments" (array of { "hypothesis", "testAction", "successMetric", "durationDays" }),
                  "suggestedFormats" (array of { "format" ("reel"|"carousel"|"image"), "recommendation", "rationale" }),
                  "postingStrategy" ({ "bestDays": string[], "bestTimes": string[], "frequencyPerWeek": number, "notes": string }),
                  "sevenDayActionPlan" (array of { "day": number, "dayName": string, "action": string, "format": string, "targetObjective": string }),
                  "limitations" (1 honest sentence in plain English).
                """;
        String userPrompt;
        try {
            userPrompt = "Summarize these social media performance totals for " + platform + " over " + dateRange + ":\n"
                    + objectMapper.writeValueAsString(req);
        } catch (Exception e) {
            userPrompt = req.toString();
        }

        Map<String, Object> aiResult = runUnifiedJsonObject(systemPrompt, userPrompt);
        if (aiResult != null && !str(aiResult.get("performanceSummary")).isEmpty()) {
            aiResult.put("qualityLabel", "TRENDVEX Intelligence");
            aiResult.put("generatedAt", Instant.now().toString());
            return aiResult;
        }
        return null;
    }

    public List<Map<String, Object>> generateEnhancedInsights(
            String platform,
            String contentType,
            String title,
            String caption,
            Map<String, Object> metrics,
            Map<String, Object> sentimentData,
            List<String> commentsSample
    ) {
        if (!isConfigured()) {
            return null;
        }

        try {
            String safeCaption = caption == null ? "" : caption.substring(0, Math.min(500, caption.length()));
            List<String> sample10 = commentsSample == null
                    ? List.of()
                    : commentsSample.subList(0, Math.min(10, commentsSample.size()));

            String prompt = String.format(
                    """
                    You are a friendly, sharp social media growth coach for TRENDVEX.
                    Analyze this %s %s in clear, plain everyday English (no jargon or provider names):
                    - Title: %s
                    - Caption/Description: %s
                    - Verified Metrics: Views: %s, Likes: %s, Comments: %s, Shares: %s, Engagement Rate: %s%%
                    - Audience Sentiment: %s%% Positive, %s%% Critical (%s comments analyzed)
                    - Comments Sample: %s

                    Generate exactly 3 practical, friendly recommendations grounded strictly in this data.
                    Return ONLY a valid JSON array of objects with keys: action, evidence, goal, confidence (high/medium/low), limitations.
                    """,
                    platform.toUpperCase(),
                    contentType,
                    title,
                    safeCaption,
                    metrics.get("views"),
                    metrics.get("likes"),
                    metrics.get("comments"),
                    metrics.get("shares"),
                    metrics.get("engagement_rate"),
                    sentimentData.get("positive"),
                    sentimentData.get("negative"),
                    sentimentData.get("sample_size"),
                    objectMapper.writeValueAsString(sample10)
            );

            List<String> order = buildProviderOrder();
            for (String p : order) {
                List<Map<String, Object>> res = switch (p) {
                    case "openai" -> callOpenAiArray(prompt);
                    case "gemini" -> callGeminiArray(prompt);
                    case "grok" -> callGrokArray(prompt);
                    default -> null;
                };
                if (res != null && !res.isEmpty()) {
                    return res;
                }
            }
            return null;
        } catch (Exception ex) {
            log.debug("Enhanced insights fallback: {}", ex.getMessage());
            return null;
        }
    }

    private List<String> buildProviderOrder() {
        String pref = properties.getAiProvider();
        List<String> order = new ArrayList<>();
        if ("gemini".equals(pref)) {
            order.add("gemini");
            order.add("grok");
            order.add("openai");
        } else if ("grok".equals(pref)) {
            order.add("grok");
            order.add("openai");
            order.add("gemini");
        } else {
            order.add("openai");
            order.add("grok");
            order.add("gemini");
        }
        return order;
    }

    private Map<String, Object> runUnifiedJsonObject(String systemPrompt, String userPrompt) {
        for (String p : buildProviderOrder()) {
            try {
                Map<String, Object> result = switch (p) {
                    case "openai" -> callOpenAiObject(systemPrompt, userPrompt);
                    case "gemini" -> callGeminiObject(systemPrompt, userPrompt);
                    case "grok" -> callGrokObject(systemPrompt, userPrompt);
                    default -> null;
                };
                if (result != null && !result.isEmpty()) {
                    return result;
                }
            } catch (Exception ex) {
                log.debug("Unified AI step failed ({}): {}", p, ex.getMessage());
            }
        }
        return null;
    }

    private Map<String, Object> callGrokObject(String systemPrompt, String userPrompt) {
        if (!grokClientService.isConfigured()) {
            return null;
        }
        GrokClientService.GrokReasoningResult res = grokClientService.reasonWithEvidence(
                systemPrompt, userPrompt, null, false, false, 0.10
        );
        return res.liveSuccess() ? res.structuredOutput() : null;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> callGrokArray(String prompt) {
        if (!grokClientService.isConfigured()) {
            return null;
        }
        GrokClientService.GrokReasoningResult res = grokClientService.reasonWithEvidence(
                "You are a friendly social media growth coach. Return strictly a JSON object with a single key \"recommendations\" containing an array of recommendation objects.",
                prompt, null, false, false, 0.10
        );
        if (res.liveSuccess() && res.structuredOutput() != null) {
            Object raw = res.structuredOutput().get("recommendations");
            if (raw != null) {
                return normalizeRecommendations(raw);
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> callOpenAiObject(String systemPrompt, String userPrompt) {
        String key = properties.getOpenaiApiKey();
        if (key.length() <= 10) {
            return null;
        }
        try {
            Map<String, Object> body = Map.of(
                    "model", "gpt-4o-mini",
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", userPrompt)
                    ),
                    "response_format", Map.of("type", "json_object"),
                    "temperature", 0.5,
                    "max_tokens", 1200
            );
            HttpJsonHelper.HttpResult res = http.postJson(
                    "https://api.openai.com/v1/chat/completions",
                    body,
                    Map.of("Authorization", "Bearer " + key),
                    TIMEOUT
            );
            if (res.statusCode() == 200 && res.json().get("choices") instanceof List<?> choices && !choices.isEmpty()) {
                Map<String, Object> first = (Map<String, Object>) choices.get(0);
                Map<String, Object> message = (Map<String, Object>) first.get("message");
                String content = stripCodeFences(String.valueOf(message.get("content")));
                return objectMapper.readValue(content, new TypeReference<>() {});
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> callOpenAiArray(String prompt) {
        String key = properties.getOpenaiApiKey();
        if (key.length() <= 10) {
            return null;
        }
        try {
            Map<String, Object> body = Map.of(
                    "model", "gpt-4o-mini",
                    "messages", List.of(
                            Map.of("role", "system", "content", "You are a professional social media growth coach. Always respond in strict valid JSON array format."),
                            Map.of("role", "user", "content", prompt)
                    ),
                    "temperature", 0.4,
                    "max_tokens", 1200
            );
            HttpJsonHelper.HttpResult res = http.postJson(
                    "https://api.openai.com/v1/chat/completions",
                    body,
                    Map.of("Authorization", "Bearer " + key),
                    TIMEOUT
            );
            if (res.statusCode() == 200 && res.json().get("choices") instanceof List<?> choices && !choices.isEmpty()) {
                Map<String, Object> first = (Map<String, Object>) choices.get(0);
                Map<String, Object> message = (Map<String, Object>) first.get("message");
                String content = stripCodeFences(String.valueOf(message.get("content")));
                Object parsed = objectMapper.readValue(content, Object.class);
                return normalizeRecommendations(parsed);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> callGeminiObject(String systemPrompt, String userPrompt) {
        String key = properties.getGeminiApiKey();
        if (key.length() <= 10) {
            return null;
        }
        try {
            String model = properties.getGeminiModel().isBlank() ? "gemini-2.5-flash" : properties.getGeminiModel();
            String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + key;
            Map<String, Object> body = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", systemPrompt + "\n\n" + userPrompt)))),
                    "generationConfig", Map.of(
                            "temperature", 0.5,
                            "maxOutputTokens", 1800,
                            "responseMimeType", "application/json"
                    )
            );
            HttpJsonHelper.HttpResult res = http.postJson(url, body, null, TIMEOUT);
            if (res.statusCode() == 200 && res.json().get("candidates") instanceof List<?> candidates && !candidates.isEmpty()) {
                Map<String, Object> first = (Map<String, Object>) candidates.get(0);
                Map<String, Object> content = (Map<String, Object>) first.get("content");
                List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
                if (parts != null && !parts.isEmpty()) {
                    String text = stripCodeFences(String.valueOf(parts.get(0).get("text")));
                    return objectMapper.readValue(text, new TypeReference<>() {});
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> callGeminiArray(String prompt) {
        String key = properties.getGeminiApiKey();
        if (key.length() <= 10) {
            return null;
        }
        try {
            String model = properties.getGeminiModel().isBlank() ? "gemini-2.5-flash" : properties.getGeminiModel();
            String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + key;
            Map<String, Object> body = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                    "generationConfig", Map.of(
                            "temperature", 0.4,
                            "maxOutputTokens", 2048,
                            "responseMimeType", "application/json"
                    )
            );
            HttpJsonHelper.HttpResult res = http.postJson(url, body, null, TIMEOUT);
            if (res.statusCode() == 200 && res.json().get("candidates") instanceof List<?> candidates && !candidates.isEmpty()) {
                Map<String, Object> first = (Map<String, Object>) candidates.get(0);
                Map<String, Object> content = (Map<String, Object>) first.get("content");
                List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
                if (parts != null && !parts.isEmpty()) {
                    String text = stripCodeFences(String.valueOf(parts.get(0).get("text")));
                    Object parsed = objectMapper.readValue(text, Object.class);
                    return normalizeRecommendations(parsed);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private List<String> sanitizeHashtags(Object raw, String platformLabel, String topic) {
        List<String> tags = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                String t = str(item).replaceAll("\\s+", "");
                if (!t.isEmpty()) {
                    tags.add(t.startsWith("#") ? t : "#" + t);
                }
            }
        }
        if (tags.isEmpty()) {
            String core = topic.replaceAll("[^a-zA-Z0-9 ]", " ").trim();
            String[] words = core.split("\\s+");
            if (words.length >= 2) {
                tags.add("#" + capitalize(words[0]) + capitalize(words[1]));
            }
            tags.add("X".equals(platformLabel) ? "#CreatorEconomy" : "#YouTubeTips");
            tags.add("#ContentStrategy");
            tags.add("#AudienceGrowth");
            tags.add("#SocialMediaInsights");
        }
        return tags.size() > 6 ? tags.subList(0, 6) : tags;
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }

    private String stripCodeFences(String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceAll("^```(?:json)?", "").replaceAll("```$", "").trim();
        }
        return trimmed;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> normalizeRecommendations(Object raw) {
        if (!(raw instanceof List<?> list)) {
            return null;
        }
        List<Map<String, Object>> normalized = new ArrayList<>();
        for (Object obj : list) {
            if (!(obj instanceof Map<?, ?> rawMap)) {
                continue;
            }
            Map<String, Object> item = (Map<String, Object>) rawMap;
            String action = str(item.get("action"));
            String evidence = str(item.get("evidence"));
            String goal = str(item.get("goal"));
            String confidence = str(item.get("confidence")).toLowerCase();
            if (!List.of("high", "medium", "low").contains(confidence)) {
                confidence = "medium";
            }
            String limitations = str(item.get("limitations") != null ? item.get("limitations") : item.get("limitation"));
            if (limitations.isEmpty()) {
                limitations = "Results depend on your audience and topic timing.";
            }

            if (!action.isEmpty() && !evidence.isEmpty()) {
                Map<String, Object> rec = new LinkedHashMap<>();
                rec.put("action", action);
                rec.put("evidence", evidence);
                rec.put("goal", goal.isEmpty() ? "Lift engagement and repeat views." : goal);
                rec.put("confidence", confidence);
                rec.put("limitations", limitations);
                normalized.add(rec);
            }
        }
        return normalized.size() >= 2 ? normalized.subList(0, Math.min(4, normalized.size())) : null;
    }

    private String str(Object obj) {
        return obj == null ? "" : String.valueOf(obj).trim();
    }
}
