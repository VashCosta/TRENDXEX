package com.trendvex.backend;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.service.GrokClientService;
import com.trendvex.backend.service.GrokToolExecutorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GrokIntelligenceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GrokClientService grokClient;

    @Autowired
    private GrokToolExecutorService toolExecutor;

    @Autowired
    private TrendvexProperties properties;

    @Test
    void testStatusNeverExposesSecretApiKey() throws Exception {
        MvcResult res = mockMvc.perform(get("/api/grok/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configured_xai_model").value("grok-4.7"))
                .andExpect(jsonPath("$.configured_xai_endpoint").value("https://api.grok.com/v1/responses"))
                .andReturn();

        String body = res.getResponse().getContentAsString();
        String key = properties.getXaiApiKey();
        if (key != null && !key.isBlank()) {
            assertFalse(body.contains(key), "Secret API key must NEVER be returned in status JSON");
        }
    }

    @Test
    void testBudgetGuardRejectsOversizedRequest() {
        String hugePrompt = "x".repeat(500_000);
        var result = grokClient.reasonWithEvidence(
                "sys", hugePrompt, Map.of(), false, false, 0.0001
        );
        assertFalse(result.liveSuccess());
        assertEquals("BUDGET_EXCEEDED", result.status());
    }

    @Test
    void testControlledToolsAuthorizeAllowedAndRejectUnknown() {
        var metrics = toolExecutor.executeTool("getAccountMetrics", Map.of("platform", "ALL"));
        assertNotNull(metrics.get("platform_scope"));

        var groups = toolExecutor.executeTool("compareContentGroups", Map.of("platform", "ALL"));
        assertNotNull(groups.get("median_views_by_content_type"));

        try {
            mockMvc.perform(post("/api/grok/tools/execute")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"tool\":\"dropDatabase\",\"args\":{}}"))
                    .andExpect(status().isBadRequest());
        } catch (Exception e) {
            fail("Unexpected exception: " + e.getMessage());
        }
    }

    @Test
    void testResearchOverviewAndAllowedTools() throws Exception {
        mockMvc.perform(get("/api/grok/research"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowed_tools").isArray())
                .andExpect(jsonPath("$.separation_note").isNotEmpty());
    }
}
