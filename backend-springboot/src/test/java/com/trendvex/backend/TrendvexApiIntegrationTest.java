package com.trendvex.backend;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.dto.ProviderFetchResult;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.model.UserSession;
import com.trendvex.backend.provider.HttpJsonHelper;
import com.trendvex.backend.provider.YouTubeProvider;
import com.trendvex.backend.repository.AppUserRepository;
import com.trendvex.backend.repository.UserSessionRepository;
import com.trendvex.backend.service.AuthService;
import com.trendvex.backend.service.XDataService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TrendvexApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository userRepo;

    @Autowired
    private UserSessionRepository sessionRepo;

    @Autowired
    private YouTubeProvider youtubeProvider;

    @Autowired
    private XDataService xDataService;

    private Cookie authCookie;

    @BeforeEach
    void setUpAuth() {
        AppUser u = new AppUser();
        u.setId(UUID.randomUUID().toString());
        u.setFullName("API Tester");
        u.setEmail("api-test-" + UUID.randomUUID() + "@example.com");
        u.setAuthProvider("EMAIL");
        u.setEmailVerified(true);
        userRepo.save(u);

        String raw = "api-session-" + UUID.randomUUID();
        UserSession s = new UserSession();
        s.setTokenHash(AuthService.sha256Hex(raw));
        s.setUserId(u.getId());
        s.setExpiresAt(Instant.now().plus(Duration.ofHours(1)));
        sessionRepo.save(s);

        authCookie = new Cookie(AuthService.SESSION_COOKIE, raw);
    }

    @Test
    void testHealth() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("healthy"));
    }

    @Test
    void testPlatforms() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/platforms"))
                .andExpect(status().isOk())
                .andReturn();

        List<Map<String, Object>> platforms = objectMapper.readValue(
                result.getResponse().getContentAsString(), new TypeReference<>() {}
        );
        assertEquals(2, platforms.size());
        List<String> names = platforms.stream().map(p -> String.valueOf(p.get("platform"))).toList();
        assertTrue(names.containsAll(List.of("youtube", "x")));
        assertFalse(names.contains("instagram"));
        boolean expectedYtConfigured = youtubeProvider.isConfigured();
        boolean expectedXConfigured = xDataService.isConfigured();
        for (Map<String, Object> p : platforms) {
            if ("youtube".equals(p.get("platform"))) {
                assertEquals(expectedYtConfigured, p.get("configured"));
                assertEquals(expectedYtConfigured ? "Ready to use" : "Sample view active", p.get("status_message"));
            } else if ("x".equals(p.get("platform"))) {
                assertEquals(expectedXConfigured, p.get("configured"));
            }
        }
    }

    @Test
    void testMissingYoutubeCredentialsReportUnconfiguredWithoutExternalCalls() {
        HttpJsonHelper mockHttp = Mockito.mock(HttpJsonHelper.class);

        TrendvexProperties emptyProps = new TrendvexProperties();
        emptyProps.setYoutubeApiKey("");
        YouTubeProvider unconfiguredProvider = new YouTubeProvider(emptyProps, mockHttp);
        assertFalse(unconfiguredProvider.isConfigured());

        ProviderFetchResult fetchResult = unconfiguredProvider.fetchVideoOrShort("dQw4w9WgXcQ");
        assertFalse(fetchResult.isSuccess());
        assertEquals("missing_credentials", fetchResult.getStatus());

        TrendvexProperties shortKeyProps = new TrendvexProperties();
        shortKeyProps.setYoutubeApiKey("12345");
        assertFalse(new YouTubeProvider(shortKeyProps, mockHttp).isConfigured());

        Mockito.verifyNoInteractions(mockHttp);
    }

    @Test
    void testDetectUrlApi() throws Exception {
        mockMvc.perform(post("/api/detect-url")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://www.youtube.com/watch?v=dQw4w9WgXcQ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.is_valid").value(true))
                .andExpect(jsonPath("$.platform").value("youtube"))
                .andExpect(jsonPath("$.content_type").value("video"));
    }

    @Test
    void testDetectInvalidUrlApi() throws Exception {
        mockMvc.perform(post("/api/detect-url")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://invalid-non-social.com/video\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.is_valid").value(false));
    }

    @Test
    @SuppressWarnings("unchecked")
    void testAnalyzeDemoYoutubeUrl() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/analyze-url")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://www.youtube.com/watch?v=dQw4w9WgXcQ\"}"))
                .andExpect(status().isOk())
                .andReturn();

        Map<String, Object> data = objectMapper.readValue(
                result.getResponse().getContentAsString(), new TypeReference<>() {}
        );
        assertEquals("youtube", data.get("platform"));
        assertEquals("video", data.get("content_type"));
        assertEquals(true, data.get("is_demo"));

        Map<String, Object> metrics = (Map<String, Object>) data.get("metrics");
        assertEquals(482500, ((Number) metrics.get("views")).intValue());

        List<Object> recs = (List<Object>) data.get("recommendations");
        assertTrue(recs.size() >= 3);

        Map<String, Object> transparency = (Map<String, Object>) data.get("transparency");
        assertNotNull(transparency.get("data_source"));
    }

    @Test
    void testListAnalysesAndExportAndDelete() throws Exception {
        MvcResult postRes = mockMvc.perform(post("/api/analyze-url")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://www.youtube.com/watch?v=dQw4w9WgXcQ\"}"))
                .andExpect(status().isOk())
                .andReturn();

        Map<String, Object> created = objectMapper.readValue(
                postRes.getResponse().getContentAsString(), new TypeReference<>() {}
        );
        String analysisId = String.valueOf(created.get("id"));

        // List
        MvcResult listRes = mockMvc.perform(get("/api/analyses").cookie(authCookie))
                .andExpect(status().isOk())
                .andReturn();
        List<Map<String, Object>> list = objectMapper.readValue(
                listRes.getResponse().getContentAsString(), new TypeReference<>() {}
        );
        assertFalse(list.isEmpty());

        // Get by ID
        mockMvc.perform(get("/api/analyses/" + analysisId).cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(analysisId));

        // Export CSV
        MvcResult csvRes = mockMvc.perform(get("/api/analyses/" + analysisId + "/report?format=csv").cookie(authCookie))
                .andExpect(status().isOk())
                .andReturn();
        String csvContentType = csvRes.getResponse().getContentType();
        assertNotNull(csvContentType);
        assertTrue(csvContentType.contains("text/csv"));
        assertTrue(csvRes.getResponse().getContentAsString().contains("TRENDVEX SOCIAL MEDIA INTELLIGENCE REPORT"));

        // Export PDF
        MvcResult pdfRes = mockMvc.perform(get("/api/analyses/" + analysisId + "/report?format=pdf").cookie(authCookie))
                .andExpect(status().isOk())
                .andReturn();
        String pdfContentType = pdfRes.getResponse().getContentType();
        assertNotNull(pdfContentType);
        assertTrue(pdfContentType.contains("application/pdf"));
        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertTrue(pdfBytes.length > 100);
        assertEquals("%PDF-", new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII));

        // Delete
        mockMvc.perform(delete("/api/analyses/" + analysisId).cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.deleted_id").value(analysisId));

        mockMvc.perform(get("/api/analyses/" + analysisId).cookie(authCookie))
                .andExpect(status().isNotFound());
    }

    @Test
    void testDashboardAndPlatformEndpoints() throws Exception {
        boolean expectedYtConfigured = youtubeProvider.isConfigured();
        boolean expectedXConfigured = xDataService.isConfigured();

        mockMvc.perform(get("/api/dashboard/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.integrations").isArray());

        mockMvc.perform(get("/api/youtube/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platform").value("youtube"))
                .andExpect(jsonPath("$.configured").value(expectedYtConfigured));

        mockMvc.perform(get("/api/x/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platform").value("x"))
                .andExpect(jsonPath("$.configured").value(expectedXConfigured));

        // Without configured transactional email provider, backend saves to DB and honestly reports 202 (never fakes delivery)
        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Jordan Lee\",\"email\":\"jordan@example.com\",\"service\":\"SERVICE 02 — YOUTUBE CHANNEL INSIGHTS\",\"message\":\"Looking for YouTube channel performance and growth reporting for our studio.\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.saved").value(true))
                .andExpect(jsonPath("$.email_delivered").value(false))
                .andExpect(jsonPath("$.email_delivery_status").value("PENDING"))
                .andExpect(jsonPath("$.email_notification_pending").value(true))
                .andExpect(jsonPath("$.code").value("PENDING_EMAIL_CONFIG"))
                .andExpect(jsonPath("$.enquiry_id").isNotEmpty());

        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"bad-email\",\"service\":\"\",\"message\":\"short\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/content/performance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/integrations/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(post("/api/integrations/youtube/connect")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"handle\":\"@trendvex\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platform").value("youtube"))
                .andExpect(jsonPath("$.configured").value(expectedYtConfigured))
                .andExpect(jsonPath("$.status").value(expectedYtConfigured ? "connected" : "credentials_missing"));
    }
}
