package com.trendvex.backend;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.dto.ProviderFetchResult;
import com.trendvex.backend.model.EvidenceRecord;
import com.trendvex.backend.provider.HttpJsonHelper;
import com.trendvex.backend.provider.PaidXApiProvider;
import com.trendvex.backend.provider.PublicMetadataProvider;
import com.trendvex.backend.provider.XProvider;
import com.trendvex.backend.service.FourModuleIntelligenceService;
import com.trendvex.backend.service.InsightValidationService;
import com.trendvex.backend.service.XDataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class XDataAndAccuracyTest {

    private HttpJsonHelper mockHttp;
    private TrendvexProperties props;
    private XProvider xProvider;
    private PublicMetadataProvider publicProvider;
    private PaidXApiProvider paidProvider;
    private XDataService xDataService;
    private InsightValidationService validationService;
    private FourModuleIntelligenceService fourModuleService;

    @BeforeEach
    void setUp() {
        mockHttp = Mockito.mock(HttpJsonHelper.class);
        props = new TrendvexProperties();
        props.setXBearerToken("AAAAAAAAAAAAAAAAAAAA_TEST_BEARER_TOKEN_123456");
        props.setXRetrievalMode("PUBLIC_METADATA_ONLY");
        xProvider = new XProvider(props, mockHttp);
        publicProvider = new PublicMetadataProvider(xProvider);
        paidProvider = new PaidXApiProvider(xProvider);
        xDataService = new XDataService(props, xProvider, publicProvider, paidProvider);
        xDataService.resetStateForTesting();
        validationService = new InsightValidationService();
        fourModuleService = new FourModuleIntelligenceService();
    }

    @Test
    void testZeroCostModeNeverCallsPaidXApi() throws Exception {
        when(mockHttp.get(contains("publish.x.com/oembed"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of(
                        "url", "https://x.com/WWE/status/2138334569854325216",
                        "author_name", "WWE",
                        "author_url", "https://x.com/WWE",
                        "html", "<blockquote class=\"twitter-tweet\"><p>2026: When @WWERomanReigns &amp; @WWERollins closed #SummerSlam pic.twitter.com/abc</p>&mdash; WWE <a href=\"https://x.com/WWE/status/2138334569854325216\">December 30, 2026</a></blockquote>"
                )));

        assertEquals("PUBLIC_METADATA_ONLY", xDataService.getRetrievalMode());
        assertFalse(xDataService.isPaidApiMode());

        ProviderFetchResult res = xDataService.fetchPost("2138334569854325216", "https://x.com/WWE/status/2138334569854325216");
        assertTrue(res.isSuccess());
        assertEquals("public_oembed", res.getStatus());
        assertEquals("PUBLIC_METADATA", res.getRawData().get("data_source_mode"));
        assertEquals("WWE (@WWE)", res.getCreator());
        assertEquals("December 30, 2026", res.getPublishedAt());
        assertEquals(List.of("#SummerSlam"), res.getTags());
        assertEquals(Boolean.TRUE, res.getRawData().get("has_media"));
        assertNull(res.getMetrics().get("impressions"));
        assertNull(res.getMetrics().get("likes"));
        assertNull(res.getMetrics().get("followers"));
        assertNull(res.getMetrics().get("video_views"));

        // Crucial guarantee: zero paid X API v2 calls ever sent in zero-cost mode
        verify(mockHttp, never()).getWithHeaders(contains("api.twitter.com"), anyMap(), anyMap(), any(Duration.class));
        assertEquals("PublicMetadataProvider", xDataService.getOperationalStatus().get("active_provider"));
    }

    @Test
    void testZeroCostModeHandlesMissingMediaAndMissingDate() throws Exception {
        when(mockHttp.get(contains("publish.x.com/oembed"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of(
                        "url", "https://x.com/creator/status/111",
                        "author_name", "Creator",
                        "author_url", "https://x.com/creator",
                        "html", "<blockquote class=\"twitter-tweet\"><p>Simple text-only post without tags</p></blockquote>"
                )));

        ProviderFetchResult res = xDataService.fetchPost("111", "https://x.com/creator/status/111");
        assertTrue(res.isSuccess());
        assertEquals("public_oembed", res.getStatus());
        assertEquals("Creator (@creator)", res.getCreator());
        assertNull(res.getPublishedAt());
        assertEquals(Boolean.FALSE, res.getRawData().get("has_media"));
        assertEquals(List.of(), res.getTags());
        assertNull(res.getMetrics().get("views"));
    }

    @Test
    void testZeroCostModeHandlesOEmbedApiError() throws Exception {
        when(mockHttp.get(contains("publish.x.com/oembed"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(404, "Not Found", Map.of()));

        ProviderFetchResult res = xDataService.fetchPost("404040", "https://x.com/ghost/status/404040");
        assertFalse(res.isSuccess());
        assertEquals("api_failure", res.getStatus());
        verify(mockHttp, never()).getWithHeaders(contains("api.twitter.com"), anyMap(), anyMap(), any(Duration.class));
    }

    @Test
    void testPaidModePostAndProfileMetricsRetrievedSuccessfullyWithMediaVideoViews() throws Exception {
        props.setXRetrievalMode("PAID_X_API");
        props.setXApiAccessMode("PAY_PER_USE_AUTHORIZED");
        props.setXApiAllowBillableReads(true);
        props.setXApiMonthlyBudgetUsd(5.0);
        Map<String, Object> tweetJson = Map.of(
                "data", Map.of(
                        "id", "2138334569854325216",
                        "text", "2026: When @WWERomanReigns & @WWERollins closed the chapter at #SummerSlam",
                        "created_at", "2026-12-30T10:00:00Z",
                        "public_metrics", Map.of(
                                "like_count", 14200,
                                "reply_count", 820,
                                "retweet_count", 3100,
                                "quote_count", 450,
                                "impression_count", 420000,
                                "bookmark_count", 610
                        ),
                        "entities", Map.of(
                                "hashtags", List.of(Map.of("tag", "SummerSlam")),
                                "mentions", List.of(Map.of("username", "WWERomanReigns"), Map.of("username", "WWERollins"))
                        )
                ),
                "includes", Map.of(
                        "users", List.of(Map.of(
                                "name", "WWE",
                                "username", "WWE",
                                "public_metrics", Map.of(
                                        "followers_count", 13500000,
                                        "following_count", 140,
                                        "tweet_count", 98000
                                )
                        )),
                        "media", List.of(Map.of(
                                "media_key", "7_123",
                                "type", "video",
                                "duration_ms", 12000,
                                "preview_image_url", "https://pbs.twimg.com/thumb.jpg",
                                "public_metrics", Map.of("view_count", 250000)
                        ))
                )
        );
        when(mockHttp.getWithHeaders(contains("/tweets/"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(200, "{}", tweetJson, Map.of("x-rate-limit-remaining", "14")));

        assertEquals("PaidXApiProvider", xDataService.getOperationalStatus().get("active_provider"));
        ProviderFetchResult res = xDataService.fetchPost("2138334569854325216", "https://x.com/WWE/status/2138334569854325216");
        assertTrue(res.isSuccess());
        assertEquals("live_success", res.getStatus());
        assertEquals(13500000L, res.getMetrics().get("followers"));
        assertEquals(140L, res.getMetrics().get("following"));
        assertEquals(98000L, res.getMetrics().get("post_count"));
        assertEquals(14200L, res.getMetrics().get("likes"));
        assertEquals(820L, res.getMetrics().get("replies"));
        assertEquals(3100L, res.getMetrics().get("reposts"));
        assertEquals(450L, res.getMetrics().get("quotes"));
        assertEquals(420000L, res.getMetrics().get("impressions"));
        assertEquals(250000L, res.getMetrics().get("video_views"));
        assertEquals("WWE (@WWE)", res.getCreator());
        assertEquals(List.of("#SummerSlam"), res.getTags());
    }

    @Test
    void testPaidModeMissingCredits402ActivatesCooldownAndFallsBackToOEmbed() throws Exception {
        props.setXRetrievalMode("PAID_X_API");
        props.setXApiAccessMode("PAY_PER_USE_AUTHORIZED");
        props.setXApiAllowBillableReads(true);
        props.setXApiMonthlyBudgetUsd(5.0);
        Map<String, Object> err402 = Map.of("detail", "credits depleted", "billing_url", "https://console.x.com");
        when(mockHttp.getWithHeaders(contains("/tweets/"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(402, "{}", err402, Map.of()));
        when(mockHttp.get(contains("publish.x.com/oembed"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of(
                        "url", "https://x.com/WWE/status/2138334569854325216",
                        "author_name", "WWE",
                        "author_url", "https://x.com/WWE",
                        "html", "<blockquote class=\"twitter-tweet\"><p>2026: When @WWERomanReigns closed #SummerSlam pic.twitter.com/abc</p>&mdash; WWE <a href=\"https://x.com/WWE/status/2138334569854325216\">December 30, 2026</a></blockquote>"
                )));

        ProviderFetchResult res = xDataService.fetchPost("2138334569854325216", "https://x.com/WWE/status/2138334569854325216");
        assertTrue(res.isSuccess());
        assertEquals("public_oembed", res.getStatus());
        assertNull(res.getMetrics().get("impressions"));
        assertNull(res.getMetrics().get("likes"));
        assertTrue(Boolean.TRUE.equals(xDataService.getOperationalStatus().get("credit_cooldown_active")));
    }

    @Test
    void testPaidModePermissionFailures403HandledHonestly() throws Exception {
        props.setXRetrievalMode("PAID_X_API");
        props.setXApiAccessMode("PAY_PER_USE_AUTHORIZED");
        props.setXApiAllowBillableReads(true);
        props.setXApiMonthlyBudgetUsd(5.0);
        when(mockHttp.getWithHeaders(contains("/users/by/username/"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(403, "Forbidden", Map.of(), Map.of()));
        when(mockHttp.get(contains("publish.x.com/oembed"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(404, "", Map.of()));

        ProviderFetchResult res = xDataService.fetchProfile("private_acct");
        assertFalse(res.isSuccess());
        assertEquals("permission_required", res.getStatus());
        assertTrue(res.getMessage().contains("403"));
    }

    @Test
    void testPaidModeMissingPublicMetricsAreNullNotZero() throws Exception {
        props.setXRetrievalMode("PAID_X_API");
        props.setXApiAccessMode("PAY_PER_USE_AUTHORIZED");
        props.setXApiAllowBillableReads(true);
        props.setXApiMonthlyBudgetUsd(5.0);
        Map<String, Object> tweetJson = Map.of(
                "data", Map.of("id", "12345", "text", "Hello world"),
                "includes", Map.of("users", List.of(Map.of("name", "Creator", "username", "creator")))
        );
        when(mockHttp.getWithHeaders(contains("/tweets/"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(200, "{}", tweetJson, Map.of()));

        ProviderFetchResult res = xProvider.fetchPost("12345", "https://x.com/creator/status/12345");
        assertTrue(res.isSuccess());
        assertNull(res.getMetrics().get("views"));
        assertNull(res.getMetrics().get("likes"));
        assertNull(res.getMetrics().get("replies"));
        assertNull(res.getMetrics().get("reposts"));
        assertNull(res.getMetrics().get("quotes"));
        assertNull(res.getMetrics().get("followers"));
        assertNull(res.getMetrics().get("following"));
        assertNull(res.getMetrics().get("video_views"));
    }

    @Test
    void testPaidModeRateLimit429MappedProperly() throws Exception {
        props.setXRetrievalMode("PAID_X_API");
        props.setXApiAccessMode("PAY_PER_USE_AUTHORIZED");
        props.setXApiAllowBillableReads(true);
        props.setXApiMonthlyBudgetUsd(5.0);
        long futureReset = Instant.now().plusSeconds(300).getEpochSecond();
        when(mockHttp.getWithHeaders(contains("/tweets/"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(429, "Too Many Requests", Map.of(),
                        Map.of("x-rate-limit-remaining", "0", "x-rate-limit-reset", String.valueOf(futureReset))));
        when(mockHttp.get(contains("publish.x.com/oembed"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(404, "", Map.of()));

        ProviderFetchResult res = xDataService.fetchPost("99999", "https://x.com/u/status/99999");
        assertFalse(res.isSuccess());
        assertEquals("rate_limited", res.getStatus());
    }

    @Test
    void testVideoMetricsUnavailableRemainsNull() throws Exception {
        Map<String, Object> tweetJson = Map.of(
                "data", Map.of(
                        "id", "555",
                        "text", "Check this clip",
                        "public_metrics", Map.of("like_count", 10)
                ),
                "includes", Map.of(
                        "users", List.of(Map.of("name", "Test", "username", "test")),
                        "media", List.of(Map.of("media_key", "7_1", "type", "video"))
                )
        );
        when(mockHttp.getWithHeaders(contains("/tweets/"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(200, "{}", tweetJson, Map.of()));

        ProviderFetchResult res = xProvider.fetchPost("555", "https://x.com/test/status/555");
        assertTrue(res.isSuccess());
        assertEquals(10L, res.getMetrics().get("likes"));
        assertNull(res.getMetrics().get("video_views"));
    }

    @Test
    void testInvalidRecommendationsAndUnsupportedClaimsRejected() {
        EvidenceRecord ev = new EvidenceRecord();
        ev.setEvidenceCode("EV-001");
        ev.setSource("PUBLIC_METADATA");
        ev.setMeasurementPeriod("CURRENT");
        ev.setStatus(InsightValidationService.STATUS_OBSERVED_PATTERN);
        Map<String, EvidenceRecord> evMap = Map.of("EV-001", ev);

        assertFalse(validationService.validateFinding("Post more", List.of("EV-001"), evMap, "OBSERVED_PATTERN", true, false, false, false).valid());
        assertFalse(validationService.validateFinding("#SummerSlam is currently trending across sports discussions.", List.of("EV-001"), evMap, "OBSERVED_PATTERN", false, false, false, false).valid());
        assertFalse(validationService.validateFinding("This post achieved high engagement and a flood of replies.", List.of("EV-001"), evMap, "OBSERVED_PATTERN", false, false, false, false).valid());
        assertFalse(validationService.validateFinding("Your retention curve dropped sharply in the first 5 seconds.", List.of("EV-001"), evMap, "OBSERVED_PATTERN", false, false, true, true).valid());
        assertTrue(validationService.validateFinding("Adding a simple question to the end of your post can invite viewers to reply.", List.of("EV-001"), evMap, "OBSERVED_PATTERN", true, false, false, false).valid());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testFourModulesSeparateContentPerformanceResearchAndRecommendations() {
        Map<String, Object> modules = fourModuleService.buildFourModules(
                "X", "post", "public_oembed",
                "2026: When @WWERomanReigns & @WWERollins closed The Shield saga at #SummerSlam",
                "December 30, 2026",
                Map.of("word_count", 12),
                Map.of("hashtags", List.of("#SummerSlam"), "mentions", List.of("@WWERomanReigns", "@WWERollins"), "has_media", true),
                false, null, "None active",
                List.of(Map.of(
                        "action", "Invite fans to reply with a memory",
                        "whyTest", "No question or call-to-action appears in the wording.",
                        "howToImplement", "Append one short question after the main line.",
                        "primaryMetric", "Replies"
                ))
        );

        Map<String, Object> content = (Map<String, Object>) modules.get("contentQuality");
        Map<String, Object> perf = (Map<String, Object>) modules.get("performanceAnalytics");
        Map<String, Object> research = (Map<String, Object>) modules.get("externalResearch");
        List<Map<String, Object>> recs = (List<Map<String, Object>>) modules.get("strategicRecommendations");

        assertEquals("ANALYSED", content.get("status"));
        assertEquals("PUBLIC_METADATA", content.get("dataSourceMode"));
        assertEquals(false, content.get("hasQuestionOrCta"));
        assertEquals("UNAVAILABLE", perf.get("status"));
        assertEquals("PUBLIC_ONLY", perf.get("metricScope"));
        assertEquals("UNAVAILABLE", research.get("status"));
        assertEquals(1, recs.size());
        assertNotNull(recs.get(0).get("limitations"));
        assertEquals("Invite fans to reply with a memory", recs.get(0).get("identifiedOpportunity"));
    }
}
