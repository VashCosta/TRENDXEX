package com.trendvex.backend;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.model.UserSession;
import com.trendvex.backend.repository.AppUserRepository;
import com.trendvex.backend.repository.UserSessionRepository;
import com.trendvex.backend.service.AuthService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AnalysisJobIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository userRepo;

    @Autowired
    private UserSessionRepository sessionRepo;

    private Cookie authCookie;

    @BeforeEach
    void setUpUser() {
        String email = "job-test-" + UUID.randomUUID() + "@example.com";
        AppUser u = new AppUser();
        u.setId(UUID.randomUUID().toString());
        u.setFullName("Job Tester");
        u.setEmail(email);
        u.setAuthProvider("EMAIL");
        u.setEmailVerified(true);
        userRepo.save(u);

        String rawToken = "test-session-" + UUID.randomUUID();
        UserSession s = new UserSession();
        s.setTokenHash(AuthService.sha256Hex(rawToken));
        s.setUserId(u.getId());
        s.setExpiresAt(Instant.now().plus(Duration.ofHours(1)));
        sessionRepo.save(s);

        authCookie = new Cookie(AuthService.SESSION_COOKIE, rawToken);
    }

    @Test
    void testUnauthenticatedJobSubmissionRejected() throws Exception {
        mockMvc.perform(post("/api/analysis/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"socialUrl\":\"https://www.youtube.com/watch?v=dQw4w9WgXcQ\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testInvalidInstagramAndSsrfRejected() throws Exception {
        mockMvc.perform(post("/api/analysis/jobs")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"socialUrl\":\"https://not-a-supported-domain.example/foo\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/analysis/jobs")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"socialUrl\":\"http://127.0.0.1:8080/internal\"}"))
                .andExpect(status().isBadRequest());

        MvcResult ig = mockMvc.perform(post("/api/analysis/jobs")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"socialUrl\":\"https://www.instagram.com/reel/ABC123/\"}"))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertTrue(ig.getResponse().getContentAsString().toLowerCase().contains("instagram"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void testYoutubeDemoJobLifecycleOwnershipAndPdfExport() throws Exception {
        MvcResult createRes = mockMvc.perform(post("/api/analysis/jobs")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"socialUrl\":\"https://www.youtube.com/watch?v=dQw4w9WgXcQ\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("QUEUED"))
                .andExpect(jsonPath("$.platform").value("YOUTUBE"))
                .andReturn();

        Map<String, Object> created = objectMapper.readValue(
                createRes.getResponse().getContentAsString(), new TypeReference<>() {}
        );
        String analysisId = String.valueOf(created.get("analysisId"));
        String ownerToken = String.valueOf(created.get("ownerToken"));
        assertNotNull(analysisId);
        assertNotNull(ownerToken);

        // Unauthorized access without session -> 401
        mockMvc.perform(get("/api/analysis/jobs/" + analysisId))
                .andExpect(status().isUnauthorized());

        // Wrong token -> 403
        mockMvc.perform(get("/api/analysis/jobs/" + analysisId)
                        .cookie(authCookie)
                        .header("X-Job-Token", "wrong-token"))
                .andExpect(status().isForbidden());

        Map<String, Object> finalState = null;
        for (int i = 0; i < 60; i++) {
            MvcResult pollRes = mockMvc.perform(get("/api/analysis/jobs/" + analysisId)
                            .cookie(authCookie)
                            .header("X-Job-Token", ownerToken))
                    .andExpect(status().isOk())
                    .andReturn();
            finalState = objectMapper.readValue(
                    pollRes.getResponse().getContentAsString(), new TypeReference<>() {}
            );
            String st = String.valueOf(finalState.get("status"));
            if ("COMPLETED".equals(st) || "PARTIALLY_COMPLETED".equals(st) || "FAILED".equals(st)) {
                break;
            }
            Thread.sleep(250);
        }

        assertNotNull(finalState);
        assertEquals("COMPLETED", finalState.get("status"));
        List<String> completedStages = (List<String>) finalState.get("completedStages");
        assertTrue(completedStages.contains("RETRIEVING_DATA"));
        assertTrue(completedStages.contains("VALIDATING_DATA"));
        assertTrue(completedStages.contains("BUILDING_DASHBOARD"));

        Map<String, Object> result = (Map<String, Object>) finalState.get("result");
        assertNotNull(result);
        String recordId = String.valueOf(result.get("analysisRecordId"));

        MvcResult pdfRes = mockMvc.perform(get("/api/analyses/" + recordId + "/report?format=pdf")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andReturn();
        byte[] bytes = pdfRes.getResponse().getContentAsByteArray();
        assertTrue(bytes.length > 100);
        assertEquals("%PDF-", new String(bytes, 0, 5, StandardCharsets.US_ASCII));
    }
}
