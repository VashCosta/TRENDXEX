package com.trendvex.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.dto.PlatformStatus;
import com.trendvex.backend.dto.ProviderFetchResult;
import com.trendvex.backend.dto.UrlDetectionResult;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.AnalysisRecord;
import com.trendvex.backend.provider.InstagramProvider;
import com.trendvex.backend.provider.XProvider;
import com.trendvex.backend.provider.YouTubeProvider;
import com.trendvex.backend.repository.AnalysisRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.text.NumberFormat;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class AnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisService.class);

    private final UrlDetectorService urlDetectorService;
    private final YouTubeProvider youtubeProvider;
    private final InstagramProvider instagramProvider;
    private final XDataService xDataService;
    private final SentimentService sentimentService;
    private final TopicService topicService;
    private final RecommendationEngine recommendationEngine;
    private final LLMService llmService;
    private final DemoDataService demoDataService;
    private final AnalysisRecordRepository repository;
    private final ObjectMapper objectMapper;
    private MongoAuthStoreService mongoAuthStore;

    @Autowired(required = false)
    public void setMongoAuthStore(MongoAuthStoreService mongoAuthStore) {
        this.mongoAuthStore = mongoAuthStore;
    }

    public AnalysisService(
            UrlDetectorService urlDetectorService,
            YouTubeProvider youtubeProvider,
            InstagramProvider instagramProvider,
            XDataService xDataService,
            SentimentService sentimentService,
            TopicService topicService,
            RecommendationEngine recommendationEngine,
            LLMService llmService,
            DemoDataService demoDataService,
            AnalysisRecordRepository repository,
            ObjectMapper objectMapper
    ) {
        this.urlDetectorService = urlDetectorService;
        this.youtubeProvider = youtubeProvider;
        this.instagramProvider = instagramProvider;
        this.xDataService = xDataService;
        this.sentimentService = sentimentService;
        this.topicService = topicService;
        this.recommendationEngine = recommendationEngine;
        this.llmService = llmService;
        this.demoDataService = demoDataService;
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public List<PlatformStatus> getPlatformStatuses() {
        boolean ytConfigured = youtubeProvider.isConfigured();
        boolean xConfigured = xDataService.isConfigured();
        boolean xPaid = xDataService.isPaidApiMode();

        return List.of(
                new PlatformStatus(
                        "youtube",
                        "YouTube",
                        ytConfigured,
                        List.of("video", "short", "channel"),
                        ytConfigured ? "Ready to use" : "Sample view active",
                        "Public channel and video details"
                ),
                new PlatformStatus(
                        "x",
                        "X",
                        xConfigured,
                        List.of("post", "profile"),
                        xPaid ? "Ready to use" : "Public post details active",
                        "Public post and profile details"
                )
        );
    }

    public Map<String, Object> analyzeUrl(String rawUrl) {
        return analyzeUrl(rawUrl, null);
    }

    public Map<String, Object> analyzeUrl(String rawUrl, String ownerUserId) {
        UrlDetectionResult detection = urlDetectorService.detectUrl(rawUrl);
        if (!detection.isValid()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    detection.getError() != null ? detection.getError() : "Invalid URL provided.");
        }

        String platform = detection.getPlatform();
        String contentType = detection.getContentType();
        String contentId = detection.getContentId();
        String normalizedUrl = detection.getNormalizedUrl();

        if ("instagram".equalsIgnoreCase(platform)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Instagram workflows are currently disabled. Supported platforms are YouTube and X.");
        }

        // Check for demo trigger URLs or demo query
        if (normalizedUrl.contains("dQw4w9WgXcQ") || rawUrl.toLowerCase().contains("demo")) {
            String demoKey = switch (platform) {
                case "youtube" -> "youtube_demo";
                case "x" -> "x_demo";
                default -> null;
            };
            if (demoKey != null) {
                Map<String, Object> demoObj = demoDataService.copyDataset(demoKey);
                if (demoObj != null) {
                    demoObj.put("id", UUID.randomUUID().toString());
                    if (ownerUserId != null) demoObj.put("owner_user_id", ownerUserId);
                    saveToDb(demoObj);
                    return demoObj;
                }
            }
        }

        // Query live provider
        ProviderFetchResult providerData = fetchFromProvider(platform, contentType, contentId, normalizedUrl);

        if (providerData == null || !providerData.isSuccess()) {
            String status = providerData != null && providerData.getStatus() != null
                    ? providerData.getStatus()
                    : "api_failure";
            String msg = providerData != null && providerData.getMessage() != null
                    ? providerData.getMessage()
                    : "Unable to retrieve platform data.";

            String nowIso = Instant.now().toString();
            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("views", null);
            metrics.put("likes", null);
            metrics.put("comments", null);
            metrics.put("shares", null);
            metrics.put("reposts", null);
            metrics.put("subscribers", null);
            metrics.put("video_count", null);
            metrics.put("engagement_rate", null);
            metrics.put("engagement_formula", "Unavailable due to missing API authorization.");
            metrics.put("duration_seconds", null);

            Map<String, Object> sentiment = new LinkedHashMap<>();
            sentiment.put("positive", 0.0);
            sentiment.put("neutral", 0.0);
            sentiment.put("negative", 0.0);
            sentiment.put("sample_size", 0);
            sentiment.put("caption_sentiment", "unavailable");
            sentiment.put("comments_sentiment", "unavailable");
            sentiment.put("sampling_limitations", msg);
            sentiment.put("themes", List.of());

            Map<String, Object> contentIntel = new LinkedHashMap<>();
            contentIntel.put("keywords", List.of());
            contentIntel.put("hashtags", List.of());
            contentIntel.put("topics", List.of());
            contentIntel.put("caption_readability", Map.of());
            contentIntel.put("hook_clarity", Map.of());
            contentIntel.put("cta_presence", Map.of());
            contentIntel.put("themes", List.of());

            Map<String, Object> rec = new LinkedHashMap<>();
            rec.put("action", "Connect your official " + capitalize(platform) + " API credentials in Settings.");
            rec.put("evidence", msg);
            rec.put("goal", "Authenticate with official platform API to unlock live statistics and audience analysis.");
            rec.put("confidence", "high");
            rec.put("limitations", "Live analysis requires authorized credentials per platform terms of service.");

            Map<String, Object> transparency = new LinkedHashMap<>();
            transparency.put("data_source", "Official " + capitalize(platform) + " API Verification");
            transparency.put("retrieved_fields", List.of());
            transparency.put("missing_fields", List.of("views", "likes", "comments", "caption", "comments"));
            transparency.put("authorization_status", "Blocked: " + msg);
            transparency.put("timestamp", nowIso);
            transparency.put("processing_limitations", List.of(msg));

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", UUID.randomUUID().toString());
            result.put("submitted_url", rawUrl);
            result.put("normalized_url", normalizedUrl);
            result.put("platform", platform);
            result.put("content_type", contentType);
            result.put("content_id", contentId);
            result.put("title", capitalize(platform) + " " + capitalize(contentType) + " (" + capitalize(status.replace('_', ' ')) + ")");
            result.put("creator", "permission_required".equals(status) ? "Authorization Required" : "Credentials Missing");
            result.put("author_url", normalizedUrl);
            result.put("published_at", null);
            result.put("thumbnail_url", null);
            result.put("permalink", normalizedUrl);
            result.put("retrieval_status", status);
            result.put("is_demo", false);
            result.put("metrics", metrics);
            result.put("sentiment", sentiment);
            result.put("content_intelligence", contentIntel);
            result.put("recommendations", List.of(rec));
            result.put("transparency", transparency);
            result.put("created_at", nowIso);
            if (ownerUserId != null) result.put("owner_user_id", ownerUserId);

            saveToDb(result);
            return result;
        }

        // Provider Succeeded - Calculate Real Metrics & Run AI Analysis
        Map<String, Object> metricsDict = new LinkedHashMap<>(providerData.getMetrics());
        Long views = toLongOrNull(metricsDict.get("views"));
        Long likes = toLongOrNull(metricsDict.get("likes"));
        Long comments = toLongOrNull(metricsDict.get("comments"));
        Long shares = toLongOrNull(metricsDict.get("shares"));
        Long reposts = toLongOrNull(metricsDict.get("reposts"));

        boolean isOEmbed = "public_oembed".equalsIgnoreCase(providerData.getStatus());
        Double engagementRate = null;
        String engagementFormula = isOEmbed
                ? "Views, likes, and replies aren't included on X's free public embed feed."
                : "Not calculable: View count isn't publicly available for this item.";
        if (views != null && views > 0) {
            long likeVal = likes != null ? likes : 0L;
            long commentVal = comments != null ? comments : 0L;
            long shareVal = shares != null ? shares : (reposts != null ? reposts : 0L);
            long interactions = likeVal + commentVal + shareVal;
            engagementRate = Math.round(((interactions / (double) views) * 100.0) * 100.0) / 100.0;

            NumberFormat nf = NumberFormat.getIntegerInstance(Locale.US);
            engagementFormula = String.format("(%s likes + %s comments + %s shares) ÷ %s views × 100",
                    nf.format(likeVal), nf.format(commentVal), nf.format(shareVal), nf.format(views));
        }
        metricsDict.put("engagement_rate", engagementRate);
        metricsDict.put("engagement_formula", engagementFormula);

        String descriptionText = providerData.getDescription() != null && !providerData.getDescription().isEmpty()
                ? providerData.getDescription()
                : (providerData.getTitle() != null ? providerData.getTitle() : "");
        List<String> retrievedComments = providerData.getRetrievedComments();
        List<String> tags = providerData.getTags();

        Map<String, Object> sentimentRes = sentimentService.analyzeDataset(descriptionText, retrievedComments);
        Map<String, Object> contentIntel = topicService.analyzeContent(descriptionText, tags);
        List<Map<String, Object>> recs = recommendationEngine.generateRecommendations(
                platform, contentType, metricsDict, sentimentRes, contentIntel
        );

        try {
            List<Map<String, Object>> llmRecs = llmService.generateEnhancedInsights(
                    platform,
                    contentType,
                    providerData.getTitle() != null ? providerData.getTitle() : "",
                    descriptionText,
                    metricsDict,
                    sentimentRes,
                    retrievedComments
            );
            if (llmRecs != null && !llmRecs.isEmpty()) {
                recs = llmRecs;
            }
        } catch (Exception ignored) {
        }

        List<String> retrievedFields = new ArrayList<>();
        for (Map.Entry<String, Object> entry : metricsDict.entrySet()) {
            if (entry.getValue() != null) {
                retrievedFields.add(entry.getKey());
            }
        }
        if (!descriptionText.isEmpty()) {
            retrievedFields.add("caption_or_description");
        }
        if (!retrievedComments.isEmpty()) {
            retrievedFields.add("comments_sample (" + retrievedComments.size() + ")");
        }

        List<String> expectedFields = List.of("views", "likes", "comments", "shares", "reposts", "duration_seconds");
        List<String> missingFields = expectedFields.stream()
                .filter(f -> metricsDict.get(f) == null)
                .toList();

        String nowIso = Instant.now().toString();
        Map<String, Object> transparency = new LinkedHashMap<>();
        transparency.put("data_source", isOEmbed
                ? "Public Post Details"
                : capitalize(platform) + " Public Details");
        transparency.put("data_source_mode", isOEmbed ? "PUBLIC_POST" : "LIVE");
        transparency.put("retrieved_fields", retrievedFields);
        transparency.put("missing_fields", missingFields);
        transparency.put("authorization_status", isOEmbed
                ? "Built from publicly visible post details."
                : "Verified public details.");
        transparency.put("timestamp", nowIso);
        transparency.put("processing_limitations", isOEmbed
                ? List.of("Built strictly from publicly visible text, author, date, and tags.")
                : List.of(
                    "Reviewed " + retrievedComments.size() + " public audience comments.",
                    "Based strictly on publicly visible information."
                ));

        Map<String, Object> analysisResult = new LinkedHashMap<>();
        analysisResult.put("id", UUID.randomUUID().toString());
        analysisResult.put("submitted_url", rawUrl);
        analysisResult.put("normalized_url", normalizedUrl);
        analysisResult.put("platform", platform);
        analysisResult.put("content_type", contentType);
        analysisResult.put("content_id", contentId);
        analysisResult.put("title", providerData.getTitle());
        analysisResult.put("creator", providerData.getCreator());
        analysisResult.put("author_url", providerData.getAuthorUrl() != null ? providerData.getAuthorUrl() : normalizedUrl);
        analysisResult.put("published_at", providerData.getPublishedAt());
        analysisResult.put("thumbnail_url", providerData.getThumbnailUrl());
        analysisResult.put("permalink", providerData.getPermalink() != null ? providerData.getPermalink() : normalizedUrl);
        analysisResult.put("retrieval_status", isOEmbed ? "public_oembed" : "live_success");
        analysisResult.put("is_demo", false);
        analysisResult.put("metrics", metricsDict);
        analysisResult.put("sentiment", sentimentRes);
        analysisResult.put("content_intelligence", contentIntel);
        analysisResult.put("recommendations", recs);
        analysisResult.put("transparency", transparency);
        analysisResult.put("created_at", nowIso);
        analysisResult.put("raw_data", providerData.getRawData());
        if (ownerUserId != null) analysisResult.put("owner_user_id", ownerUserId);

        saveToDb(analysisResult);
        return analysisResult;
    }

    private ProviderFetchResult fetchFromProvider(String platform, String contentType, String contentId, String normalizedUrl) {
        if ("youtube".equals(platform)) {
            if ("video".equals(contentType) || "short".equals(contentType)) {
                return youtubeProvider.fetchVideoOrShort(contentId);
            } else if ("channel".equals(contentType)) {
                return youtubeProvider.fetchChannel(contentId);
            }
        } else if ("x".equals(platform)) {
            if ("post".equals(contentType)) {
                return xDataService.fetchPost(contentId, normalizedUrl);
            } else if ("profile".equals(contentType)) {
                return xDataService.fetchProfile(contentId);
            }
        }
        return ProviderFetchResult.failure("api_failure", "Unsupported platform/content type.");
    }

    public Map<String, Object> getAnalysisById(String analysisId) {
        Optional<AnalysisRecord> found = repository.findById(analysisId);
        if (found.isPresent()) {
            return recordToMap(found.get());
        }
        for (Map<String, Object> demo : demoDataService.getAllDatasets().values()) {
            if (analysisId.equals(demo.get("id"))) {
                return demo;
            }
        }
        return null;
    }

    public Map<String, Object> getAnalysisByIdForUser(String analysisId, String ownerUserId) {
        Optional<AnalysisRecord> found = repository.findById(analysisId);
        if (found.isPresent()) {
            AnalysisRecord r = found.get();
            if (r.getOwnerUserId() != null && !r.getOwnerUserId().equals(ownerUserId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized to access this analysis record.");
            }
            return recordToMap(r);
        }
        return null;
    }

    public List<Map<String, Object>> listAnalysesForUser(String ownerUserId, int limit) {
        List<AnalysisRecord> records = repository.findByOwnerUserIdOrderByCreatedAtDesc(ownerUserId, PageRequest.of(0, limit));
        return records.stream()
                .filter(r -> !"instagram".equalsIgnoreCase(r.getPlatform()))
                .map(this::recordToMap)
                .toList();
    }

    public boolean deleteAnalysisForUser(String analysisId, String ownerUserId) {
        Optional<AnalysisRecord> found = repository.findById(analysisId);
        if (found.isEmpty()) {
            return false;
        }
        AnalysisRecord r = found.get();
        if (r.getOwnerUserId() != null && !r.getOwnerUserId().equals(ownerUserId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized to delete this analysis record.");
        }
        repository.deleteById(analysisId);
        return true;
    }

    public List<Map<String, Object>> listAnalyses(int limit) {
        List<AnalysisRecord> records = repository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, limit));
        if (records.isEmpty()) {
            List<Map<String, Object>> seeded = new ArrayList<>();
            for (String key : demoDataService.getAllDatasets().keySet()) {
                if ("instagram_demo".equals(key)) {
                    continue;
                }
                Map<String, Object> copy = demoDataService.copyDataset(key);
                saveToDb(copy);
                seeded.add(copy);
            }
            return seeded;
        }
        return records.stream()
                .filter(r -> !"instagram".equalsIgnoreCase(r.getPlatform()))
                .map(this::recordToMap)
                .toList();
    }

    public boolean deleteAnalysis(String analysisId) {
        if (!repository.existsById(analysisId)) {
            return false;
        }
        repository.deleteById(analysisId);
        return true;
    }

    private void saveToDb(Map<String, Object> result) {
        try {
            AnalysisRecord record = new AnalysisRecord();
            record.setId(String.valueOf(result.get("id")));
            record.setOwnerUserId(asNullableString(result.get("owner_user_id")));
            record.setSubmittedUrl(String.valueOf(result.get("submitted_url")));
            record.setNormalizedUrl(String.valueOf(result.get("normalized_url")));
            record.setPlatform(String.valueOf(result.get("platform")));
            record.setContentType(String.valueOf(result.get("content_type")));
            record.setContentId(asNullableString(result.get("content_id")));
            record.setTitle(asNullableString(result.get("title")));
            record.setCreator(asNullableString(result.get("creator")));
            record.setAuthorUrl(asNullableString(result.get("author_url")));
            record.setPublishedAt(asNullableString(result.get("published_at")));
            record.setThumbnailUrl(asNullableString(result.get("thumbnail_url")));
            record.setPermalink(asNullableString(result.get("permalink")));
            record.setRetrievalStatus(result.get("retrieval_status") != null
                    ? String.valueOf(result.get("retrieval_status"))
                    : "live_success");
            record.setDemo(Boolean.TRUE.equals(result.get("is_demo")));
            record.setMetricsJson(objectMapper.writeValueAsString(result.getOrDefault("metrics", Map.of())));
            record.setSentimentJson(objectMapper.writeValueAsString(result.getOrDefault("sentiment", Map.of())));
            record.setContentIntelligenceJson(objectMapper.writeValueAsString(result.getOrDefault("content_intelligence", Map.of())));
            record.setRecommendationsJson(objectMapper.writeValueAsString(result.getOrDefault("recommendations", List.of())));
            record.setTransparencyJson(objectMapper.writeValueAsString(result.getOrDefault("transparency", Map.of())));
            record.setRawDataJson(result.get("raw_data") != null ? objectMapper.writeValueAsString(result.get("raw_data")) : null);
            record.setCreatedAt(Instant.now());
            repository.save(record);
            if (mongoAuthStore != null && mongoAuthStore.isAvailable()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> metricsMap = result.get("metrics") instanceof Map<?, ?> m
                        ? (Map<String, Object>) m
                        : Map.of();
                mongoAuthStore.saveSocialPost(record, metricsMap);
                Map<String, Object> meta = new LinkedHashMap<>();
                meta.put("platform", record.getPlatform());
                meta.put("content_type", record.getContentType());
                meta.put("url", record.getNormalizedUrl());
                meta.put("analysis_id", record.getId());
                mongoAuthStore.recordActivity(
                        "analysis-" + record.getId(),
                        record.getOwnerUserId(),
                        null,
                        "ANALYSIS_CREATED",
                        "Analysed " + record.getPlatform() + " " + record.getContentType(),
                        null,
                        meta,
                        record.getCreatedAt()
                );
            }
        } catch (Exception ex) {
            log.error("Failed to persist analysis record id={} (errorType={})", result.get("id"), ex.getClass().getSimpleName());
        }
    }

    private Map<String, Object> recordToMap(AnalysisRecord record) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", record.getId());
        map.put("submitted_url", record.getSubmittedUrl());
        map.put("normalized_url", record.getNormalizedUrl());
        map.put("platform", record.getPlatform());
        map.put("content_type", record.getContentType());
        map.put("content_id", record.getContentId());
        map.put("title", record.getTitle());
        map.put("creator", record.getCreator());
        map.put("author_url", record.getAuthorUrl());
        map.put("published_at", record.getPublishedAt());
        map.put("thumbnail_url", record.getThumbnailUrl());
        map.put("permalink", record.getPermalink());
        map.put("retrieval_status", record.getRetrievalStatus());
        map.put("is_demo", record.isDemo());
        map.put("metrics", parseMap(record.getMetricsJson()));
        map.put("sentiment", parseMap(record.getSentimentJson()));
        map.put("content_intelligence", parseMap(record.getContentIntelligenceJson()));
        map.put("recommendations", parseList(record.getRecommendationsJson()));
        map.put("transparency", parseMap(record.getTransparencyJson()));
        map.put("created_at", record.getCreatedAt() != null ? record.getCreatedAt().toString() : Instant.now().toString());
        return map;
    }

    private Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private List<Map<String, Object>> parseList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private Long toLongOrNull(Object obj) {
        if (obj instanceof Number n) {
            return n.longValue();
        }
        return null;
    }

    private String asNullableString(Object obj) {
        return obj == null ? null : String.valueOf(obj);
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
