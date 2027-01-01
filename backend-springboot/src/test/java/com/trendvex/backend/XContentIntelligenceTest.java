package com.trendvex.backend;

import com.trendvex.backend.service.InsightValidationService;
import com.trendvex.backend.service.ReportService;
import com.trendvex.backend.service.XContentIntelligenceService;
import com.trendvex.backend.model.EvidenceRecord;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class XContentIntelligenceTest {

    private final XContentIntelligenceService intelService = new XContentIntelligenceService();
    private final InsightValidationService validationService = new InsightValidationService();
    private final ReportService reportService = new ReportService();

    @Test
    @SuppressWarnings("unchecked")
    void testPostContentAnalysisExtractsAllDimensionsWithoutMetrics() {
        Map<String, Object> analysis = intelService.analysePost(
                "2026: When @WWERomanReigns & @WWERollins closed the final chapter at #SummerSlam https://t.co/xyz",
                "WWE (@WWE)",
                "https://x.com/WWE/status/2138334569854325216",
                "December 30, 2026",
                List.of("#SummerSlam"),
                List.of("@WWERomanReigns", "@WWERollins"),
                true,
                "PUBLIC_METADATA"
        );

        assertEquals("POST_CONTENT_ANALYSIS", analysis.get("analysisType"));
        assertEquals("PUBLIC_METADATA", analysis.get("retrievalMode"));
        assertEquals(List.of("#SummerSlam"), analysis.get("hashtags"));
        assertEquals(List.of("@WWERomanReigns", "@WWERollins"), analysis.get("mentions"));
        assertEquals(List.of("https://t.co/xyz"), analysis.get("urls"));
        assertEquals(Boolean.FALSE, analysis.get("hasCta"));
        assertEquals(Boolean.FALSE, analysis.get("hasQuestion"));
        assertEquals(Boolean.TRUE, analysis.get("hasMedia"));

        Map<String, Object> media = (Map<String, Object>) analysis.get("mediaMetadata");
        assertEquals(Boolean.FALSE, media.get("visualInspected"));

        Map<String, Object> hook = (Map<String, Object>) analysis.get("hookAnalysis");
        assertEquals("STRONG_CONTEXT", hook.get("rating"));

        Map<String, Object> coverage = intelService.buildDataCoverage("POST_CONTENT_ANALYSIS", analysis, false);
        List<String> retrieved = (List<String>) coverage.get("retrieved");
        List<String> unavailable = (List<String>) coverage.get("unavailable");
        assertTrue(retrieved.stream().anyMatch(s -> s.contains("post text")));
        assertTrue(unavailable.stream().anyMatch(s -> s.toLowerCase().contains("impressions")));

        // Grounded recommendations generated even with zero numerical metrics
        List<Map<String, Object>> recs = intelService.buildGroundedPostRecommendations(analysis, "X");
        assertTrue(recs.size() >= 2);
        assertNotNull(recs.get(0).get("identifiedOpportunity"));
        assertNotNull(recs.get(0).get("supportingContentEvidence"));
        assertNotNull(recs.get(0).get("limitations"));
        assertTrue(recs.get(0).get("evidenceIds") instanceof List<?> l && !l.isEmpty());
    }

    @Test
    void testProfileIdentificationDoesNotFabricatePosts() {
        Map<String, Object> profile = intelService.buildProfileIdentification(
                "WWE (@WWE)", "WWE", "https://x.com/WWE", "PUBLIC_METADATA"
        );
        assertEquals("PROFILE_IDENTIFICATION", profile.get("analysisType"));
        assertEquals(0, profile.get("recentPostsRetrieved"));
        assertTrue(String.valueOf(profile.get("note")).toLowerCase().contains("individual x post"));
    }

    @Test
    void testUnsupportedTrendClaimsRejectedInMetadataOnlyMode() {
        EvidenceRecord ev = new EvidenceRecord();
        ev.setEvidenceCode("EV-001");
        ev.setSource("PUBLIC_METADATA");
        ev.setMeasurementPeriod("CURRENT");
        ev.setStatus(InsightValidationService.STATUS_OBSERVED_PATTERN);
        Map<String, EvidenceRecord> evMap = Map.of("EV-001", ev);

        assertFalse(validationService.validateFinding(
                "#SummerSlam is trending worldwide today.",
                List.of("EV-001"), evMap, "OBSERVED_PATTERN", false, false, false, false
        ).valid());
    }

    @Test
    void testReportGenerationWorksWithPartialMetadataOnlyData() {
        Map<String, Object> partial = new LinkedHashMap<>();
        partial.put("platform", "x");
        partial.put("content_type", "post");
        partial.put("title", "2026: Final chapter at #SummerSlam");
        partial.put("creator", "WWE (@WWE)");
        partial.put("normalized_url", "https://x.com/WWE/status/2138334569854325216");
        partial.put("retrieval_status", "public_oembed");
        partial.put("is_demo", false);
        partial.put("metrics", Map.of("engagement_formula", "Views and likes not available."));
        partial.put("sentiment", Map.of());
        partial.put("content_intelligence", Map.of());
        partial.put("recommendations", List.of(Map.of(
                "action", "Add a short question",
                "evidence", "No question in wording",
                "goal", "Invite replies",
                "confidence", "medium",
                "limitations", "Public metadata only"
        )));
        partial.put("transparency", Map.of(
                "data_source", "PUBLIC_METADATA",
                "retrieved_fields", List.of("post_text"),
                "missing_fields", List.of("views", "likes"),
                "authorization_status", "X public content metadata retrieved successfully."
        ));

        String csv = reportService.generateCsv(partial);
        assertTrue(csv.contains("Not available with current X API access."));
        assertTrue(csv.contains("Add a short question"));

        byte[] pdf = reportService.generatePdf(partial);
        assertTrue(pdf.length > 100);
        assertEquals("%PDF-", new String(pdf, 0, 5, StandardCharsets.US_ASCII));
    }
}
