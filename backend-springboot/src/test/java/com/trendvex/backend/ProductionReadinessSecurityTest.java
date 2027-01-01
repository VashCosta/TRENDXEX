package com.trendvex.backend;

import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.model.UserSession;
import com.trendvex.backend.repository.AppUserRepository;
import com.trendvex.backend.repository.UserSessionRepository;
import com.trendvex.backend.repository.XCompetitorRepository;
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

import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies authentication gates and cross-user isolation (IDOR prevention)
 * on X Intelligence endpoints using the real SessionAuthFilter cookie flow.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductionReadinessSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepo;

    @Autowired
    private UserSessionRepository userSessionRepo;

    @Autowired
    private XCompetitorRepository compRepo;

    @BeforeEach
    void cleanCompetitors() {
        compRepo.deleteAll();
    }

    @Test
    void xIntelligenceEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/x/intel/overview")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/x/intel/providers")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/x/intel/competitors")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/x/intel/competitors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"handle\":\"demo\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/x/intel/competitors/demo")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/x/intel/import/json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"posts\":[]}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/x/intel/advisor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Summary?\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/x/intel/strategy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"niche\":\"tech\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/x/intel/export/csv")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/x/intel/export/pdf")).andExpect(status().isUnauthorized());
    }

    @Test
    void xCompetitorOwnershipPreventsCrossUserAccessAndDeletion() throws Exception {
        Cookie userACookie = createSessionCookie("idor-user-a@trendvex.in", "User A", "USER");
        Cookie userBCookie = createSessionCookie("idor-user-b@trendvex.in", "User B", "USER");

        // User A creates a competitor record
        mockMvc.perform(post("/api/x/intel/competitors")
                        .cookie(userACookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"handle\":\"comp_alpha\",\"display_name\":\"Alpha\",\"notes\":\"Private note\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.handle").value("comp_alpha"));

        // User B listing competitors must NOT see User A's record
        mockMvc.perform(get("/api/x/intel/competitors").cookie(userBCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        // User B attempting to overwrite User A's competitor must receive 403
        mockMvc.perform(post("/api/x/intel/competitors")
                        .cookie(userBCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"handle\":\"comp_alpha\",\"display_name\":\"Hijacked\",\"notes\":\"Attempt\"}"))
                .andExpect(status().isForbidden());

        // User B attempting to delete User A's competitor must receive 403
        mockMvc.perform(delete("/api/x/intel/competitors/comp_alpha").cookie(userBCookie))
                .andExpect(status().isForbidden());

        // User A can still see and delete their own competitor
        mockMvc.perform(get("/api/x/intel/competitors").cookie(userACookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].handle").value("comp_alpha"));

        mockMvc.perform(delete("/api/x/intel/competitors/comp_alpha").cookie(userACookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deleted").value("comp_alpha"));
    }

    private Cookie createSessionCookie(String email, String fullName, String role) {
        AppUser user = appUserRepo.findByEmailIgnoreCase(email).orElseGet(() -> {
            AppUser u = new AppUser();
            u.setId(UUID.randomUUID().toString());
            u.setEmail(email);
            u.setFullName(fullName);
            u.setAuthProvider("EMAIL");
            u.setEmailVerified(true);
            u.setRole(role);
            u.setCreatedAt(Instant.now());
            return appUserRepo.save(u);
        });
        String rawToken = "sec-test-" + UUID.randomUUID();
        UserSession session = new UserSession();
        session.setTokenHash(AuthService.sha256Hex(rawToken));
        session.setUserId(user.getId());
        session.setUserAgent("JUnit");
        session.setCreatedAt(Instant.now());
        session.setExpiresAt(Instant.now().plusSeconds(3600));
        session.setRevoked(false);
        userSessionRepo.save(session);
        return new Cookie(AuthService.SESSION_COOKIE, rawToken);
    }
}
