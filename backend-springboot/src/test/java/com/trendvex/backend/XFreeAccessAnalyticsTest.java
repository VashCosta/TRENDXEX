package com.trendvex.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.dto.ProviderFetchResult;
import com.trendvex.backend.provider.HttpJsonHelper;
import com.trendvex.backend.provider.XProvider;
import com.trendvex.backend.repository.AnalysisRecordRepository;
import com.trendvex.backend.service.XAnalyticsEngineService;
import com.trendvex.backend.service.XDataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * Tests all 10 required X Free-Access Analytics Dashboard scenarios.
 */
class XFreeAccessAnalyticsTest {

    private HttpJsonHelper mockHttp;
    private TrendvexProperties props;
    private XProvider xProvider;
    private XAnalyticsEngineService analyticsEngine;

    @BeforeEach
    void setUp() {
        mockHttp = Mockito.mock(HttpJsonHelper.class);
        props = new TrendvexProperties();
        props.setXBearerToken("TEST_BEARER_TOKEN_1234567890");
        xProvider = new XProvider(props, mockHttp);
        analyticsEngine = new XAnalyticsEngineService(
                Mockito.mock(AnalysisRecordRepository.class),
                Mockito.mock(XDataService.class),
                new ObjectMapper()
        );
    }

    @Test
    void test1_validCredentialsUserById() throws Exception {
        when(mockHttp.getWithHeaders(contains("/users/7517222"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(200, "{}", Map.of(
                        "data", Map.of(
                                "id", "7517222", "name", "WWE", "username", "WWE",
                                "public_metrics", Map.of("followers_count", 13000000, "tweet_count", 95000)
                        )
                ), Map.of()));
        ProviderFetchResult res = xProvider.fetchUserById("7517222");
        assertTrue(res.isSuccess());
        assertEquals(13000000L, res.getMetrics().get("followers"));
    }

    @Test
    void test2_invalidBearerToken401() throws Exception {
        when(mockHttp.getWithHeaders(contains("/users/7517222"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(401, "Unauthorized", Map.of(), Map.of()));
        ProviderFetchResult res = xProvider.fetchUserById("7517222");
        assertFalse(res.isSuccess());
        assertEquals("permission_required", res.getStatus());
    }

    @Test
    @SuppressWarnings("unchecked")
    void test3_validProfileNoAccessiblePosts() throws Exception {
        when(mockHttp.getWithHeaders(contains("/users/1/tweets"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(200, "{}", Map.of("meta", Map.of("result_count", 0)), Map.of()));
        Map<String, Object> out = analyticsEngine.computeAnalytics(List.of(), Map.of(), false);
        Map<String, Object> ov = (Map<String, Object>) out.get("overview");
        assertEquals(0, ov.get("total_posts"));
        assertEquals(XAnalyticsEngineService.UNAVAILABLE_LABEL, ov.get("followers"));
        Map<String, Object> api = (Map<String, Object>) out.get("api_reported_metrics");
        assertNull(api.get("avg_likes"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void test4_paginationNextTokenAndDeduplication() throws Exception {
        when(mockHttp.getWithHeaders(contains("/users/1/tweets"), argThat(p -> !p.containsKey("pagination_token")), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(200, "{}", Map.of(
                        "data", List.of(Map.of("id", "t1", "text", "First post #WWE", "created_at", "2026-12-29T10:00:00Z")),
                        "meta", Map.of("next_token", "page2")
                ), Map.of()));
        when(mockHttp.getWithHeaders(contains("/users/1/tweets"), argThat(p -> "page2".equals(p.get("pagination_token"))), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(200, "{}", Map.of(
                        "data", List.of(
                                Map.of("id", "t1", "text", "Duplicate post", "created_at", "2026-12-29T10:00:00Z"),
                                Map.of("id", "t2", "text", "Second post #WWE", "created_at", "2026-12-30T10:00:00Z")
                        ),
                        "meta", Map.of()
                ), Map.of()));

        Map<String, Object> res = xProvider.fetchUserTweetsPaginated("1", 3, 10);
        assertTrue(Boolean.TRUE.equals(res.get("success")));
        List<Map<String, Object>> posts = (List<Map<String, Object>>) res.get("posts");
        assertEquals(2, posts.size());
        assertEquals(2, res.get("pages_fetched"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void test5_postsWithPublicMetricsCalculateExactAveragesAndEngagementRate() {
        List<Map<String, Object>> posts = List.of(
                Map.of("id", "1", "text", "Remember #WWE", "created_at", "2026-12-29T10:00:00Z", "likes", 100L, "replies", 20L, "reposts", 30L, "quotes", 0L, "impressions", 1000L, "followers", 5000L),
                Map.of("id", "2", "text", "Which #WWE match?", "created_at", "2026-12-30T10:00:00Z", "likes", 200L, "replies", 40L, "reposts", 60L, "quotes", 0L, "impressions", 2000L, "followers", 5000L)
        );
        Map<String, Object> out = analyticsEngine.computeAnalytics(posts, Map.of(), false);
        Map<String, Object> api = (Map<String, Object>) out.get("api_reported_metrics");
        assertEquals(150.0, api.get("avg_likes"));
        assertEquals(30.0, api.get("avg_replies"));
        assertEquals(45.0, api.get("avg_reposts"));
        assertEquals(15.0, api.get("engagement_rate"));
        assertEquals(5000L, api.get("followers"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void test6_postsWithoutPublicMetricsAreNullNeverZero() {
        List<Map<String, Object>> posts = List.of(
                Map.of("id", "1", "text", "Text only #News", "created_at", "December 30, 2026")
        );
        Map<String, Object> out = analyticsEngine.computeAnalytics(posts, Map.of(), false);
        Map<String, Object> api = (Map<String, Object>) out.get("api_reported_metrics");
        assertNull(api.get("avg_likes"));
        assertNull(api.get("avg_replies"));
        assertNull(api.get("engagement_rate"));
        assertEquals(XAnalyticsEngineService.UNAVAILABLE_LABEL, api.get("engagement_formula"));
    }

    @Test
    void test7_rateLimitResponse429() throws Exception {
        when(mockHttp.getWithHeaders(contains("/tweets/search/recent"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(429, "Rate limit", Map.of(), Map.of()));
        Map<String, Object> res = xProvider.searchRecentTweetsPaginated("from:WWE", 2, 10);
        assertFalse(Boolean.TRUE.equals(res.get("success")));
        assertEquals("rate_limited", res.get("status"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void test8_partialApiResponseReturnsRetrievedPosts() throws Exception {
        when(mockHttp.getWithHeaders(contains("/users/1/tweets"), argThat(p -> !p.containsKey("pagination_token")), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(200, "{}", Map.of(
                        "data", List.of(Map.of("id", "p1", "text", "Loaded page 1")),
                        "meta", Map.of("next_token", "page2")
                ), Map.of()));
        when(mockHttp.getWithHeaders(contains("/users/1/tweets"), argThat(p -> "page2".equals(p.get("pagination_token"))), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResultWithHeaders(429, "Limit", Map.of(), Map.of()));

        Map<String, Object> res = xProvider.fetchUserTweetsPaginated("1", 3, 10);
        assertTrue(Boolean.TRUE.equals(res.get("partial")));
        assertEquals(1, ((List<?>) res.get("posts")).size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void test9_missingFollowerMetricsReportedUnavailable() {
        List<Map<String, Object>> posts = List.of(
                Map.of("id", "1", "text", "Hello world", "likes", 10L)
        );
        Map<String, Object> out = analyticsEngine.computeAnalytics(posts, Map.of(), false);
        Map<String, Object> ov = (Map<String, Object>) out.get("overview");
        assertEquals(false, ov.get("has_followers"));
        assertEquals(XAnalyticsEngineService.UNAVAILABLE_LABEL, ov.get("followers"));
    }

    @Test
    void test10_apiConnectionFailureHandledGracefully() throws Exception {
        when(mockHttp.getWithHeaders(contains("/users/7517222"), anyMap(), anyMap(), any(Duration.class)))
                .thenThrow(new RuntimeException("Connection timed out"));
        ProviderFetchResult res = xProvider.fetchUserById("7517222");
        assertFalse(res.isSuccess());
        assertEquals("api_failure", res.getStatus());
        assertTrue(res.getMessage().contains("Connection timed out"));
    }
}
