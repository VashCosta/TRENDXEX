package com.trendvex.backend;

import com.mongodb.MongoTimeoutException;
import com.mongodb.client.MongoDatabase;
import com.trendvex.backend.config.MongoAtlasConfig;
import com.trendvex.backend.model.MongoHealthDocument;
import com.trendvex.backend.service.MongoStatusService;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MongoAtlasConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testUnconfiguredMongoStatusIsHonestAndDoesNotBreakStartup() throws Exception {
        mockMvc.perform(get("/api/db/mongo/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configured").value(false))
                .andExpect(jsonPath("$.connected").value(false))
                .andExpect(jsonPath("$.connection_state").value("DISCONNECTED"))
                .andExpect(jsonPath("$.connection_type").value("unset"))
                .andExpect(jsonPath("$.database").value("trendvex"))
                .andExpect(jsonPath("$.primary_auth_storage").value("JPA_EXISTING_PRESERVED"))
                .andExpect(jsonPath("$.migration_performed").value(false))
                .andExpect(jsonPath("$.indexes_defined").value(MongoAtlasConfig.RECOMMENDED_INDEXES.size()));

        mockMvc.perform(post("/api/db/mongo/verify-rw"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.verified").value(false))
                .andExpect(jsonPath("$.status").value("NOT_CONFIGURED"));
    }

    @Test
    void testReadWriteProbeWorksAndSanitizesErrorsWithoutLeakingSecrets() {
        MongoAtlasConfig cfg = new MongoAtlasConfig();
        ReflectionTestUtils.setField(cfg, "mongoUri", "mongodb+srv://secret_user:secret_pass@fake.mongodb.net/trendvex");
        ReflectionTestUtils.setField(cfg, "mongoDatabase", "trendvex");

        MongoTemplate mockTemplate = Mockito.mock(MongoTemplate.class);
        MongoDatabase mockDb = Mockito.mock(MongoDatabase.class);
        IndexOperations mockIdx = Mockito.mock(IndexOperations.class);

        when(mockTemplate.getDb()).thenReturn(mockDb);
        when(mockDb.getName()).thenReturn("trendvex");
        when(mockDb.runCommand(any(Document.class))).thenReturn(new Document("ok", 1.0));
        when(mockTemplate.getCollectionNames()).thenReturn(Set.of("users", "analyses"));
        when(mockTemplate.indexOps(anyString())).thenReturn(mockIdx);
        when(mockTemplate.save(any(MongoHealthDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mockTemplate.findById(anyString(), eq(MongoHealthDocument.class))).thenAnswer(inv ->
                new MongoHealthDocument(inv.getArgument(0), "trendvex-rw-check", java.time.Instant.now()));

        MongoStatusService svc = new MongoStatusService(cfg, mockTemplate);

        Map<String, Object> statusRes = svc.getStatus();
        assertEquals(true, statusRes.get("connected"));
        assertEquals("CONNECTED", statusRes.get("connection_state"));
        assertEquals("CONNECTED", statusRes.get("status"));
        assertEquals("mongodb+srv", statusRes.get("connection_type"));
        assertFalse(statusRes.toString().contains("secret_pass"));
        assertFalse(statusRes.toString().contains("secret_user"));
        assertFalse(statusRes.toString().contains("mongodb+srv://"));

        Map<String, Object> rwRes = svc.verifyReadWrite();
        assertEquals(true, rwRes.get("verified"));
        assertEquals("mongo_health_checks", rwRes.get("diagnostic_collection"));
        assertEquals(true, rwRes.get("write_ok"));
        assertEquals(true, rwRes.get("read_ok"));
        assertEquals(true, rwRes.get("delete_ok"));

        // Timeout error sanitized (zero secret leak)
        when(mockDb.runCommand(any(Document.class))).thenThrow(new MongoTimeoutException("mongodb+srv://secret_user:secret_pass@fake.mongodb.net"));
        Map<String, Object> errRes = svc.getStatus();
        assertEquals(false, errRes.get("connected"));
        assertEquals("DISCONNECTED", errRes.get("connection_state"));
        assertEquals("CONNECTION_ERROR", errRes.get("status"));
        assertFalse(String.valueOf(errRes.get("message")).contains("secret_pass"));
        assertFalse(String.valueOf(errRes.get("message")).contains("secret_user"));
    }

    @Test
    void testRecommendedIndexesIncludeCriticalCollections() {
        var names = MongoAtlasConfig.RECOMMENDED_INDEXES.stream().map(MongoAtlasConfig.IndexSpec::name).toList();
        assertTrue(names.contains("idx_users_normalized_email_unique"));
        assertTrue(names.contains("idx_pending_reg_normalized_email_unique"));
        assertTrue(names.contains("idx_pending_reg_ttl"));
        assertTrue(names.contains("idx_auth_otps_lookup"));
        assertTrue(names.contains("idx_auth_otps_ttl"));
        assertTrue(names.contains("idx_password_resets_lookup"));
        assertTrue(names.contains("idx_password_resets_ttl"));
        assertTrue(names.contains("idx_social_posts_platform_ext_unique"));
        assertTrue(names.contains("idx_snapshots_owner_platform_captured"));
        assertTrue(names.contains("idx_ai_insights_owner_created"));
        assertTrue(names.contains("idx_enquiries_created"));
        assertTrue(names.contains("idx_email_verifications_ttl"));
        assertTrue(names.contains("idx_reports_owner_generated"));
        assertTrue(names.contains("idx_health_ttl"));
        assertTrue(names.contains("idx_user_activities_user_time"));
        assertTrue(names.contains("idx_user_activities_time"));
    }
}
