package com.trendvex.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.dto.ExperimentRequest;
import com.trendvex.backend.dto.OutcomeRequest;
import com.trendvex.backend.model.EvidenceRecord;
import com.trendvex.backend.model.Experiment;
import com.trendvex.backend.model.ExperimentOutcome;
import com.trendvex.backend.repository.ExperimentOutcomeRepository;
import com.trendvex.backend.repository.ExperimentRepository;
import com.trendvex.backend.service.DataQualityService;
import com.trendvex.backend.service.ExperimentPlanningService;
import com.trendvex.backend.service.InsightValidationService;
import com.trendvex.backend.service.MetricNormalizationService;
import com.trendvex.backend.service.MetricNormalizationService.NormalizedContentMetrics;
import com.trendvex.backend.service.OutcomeEvaluationService;
import com.trendvex.backend.service.PatternDetectionService;
import com.trendvex.backend.service.PerformanceDiagnosisService;
import com.trendvex.backend.service.SocialDataCollectionService.CollectedDataset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IntelligenceEngineTest {

    private final MetricNormalizationService normalization = new MetricNormalizationService();
    private final DataQualityService quality = new DataQualityService();
    private final InsightValidationService validation = new InsightValidationService();
    private final PatternDetectionService patterns = new PatternDetectionService();
    private final PerformanceDiagnosisService diagnosis = new PerformanceDiagnosisService(patterns);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExperimentPlanningService experimentPlanningService;

    @Autowired
    private OutcomeEvaluationService outcomeEvaluationService;

    @Autowired
    private ExperimentRepository experimentRepository;

    @Autowired
    private ExperimentOutcomeRepository outcomeRepository;

    @Autowired
    private ObjectMapper objectMapper;

    // 1. Missing metric values
    @Test
    void testMissingMetricValuesHandledHonestly() {
        var norm = normalization.normalize(Map.of(
                "platform", "youtube",
                "content_id", "vid-missing",
                "metrics", Map.of("likes", 120)
        ));
        assertNull(norm.views());
        assertNull(norm.engagementRate());
        assertTrue(norm.hasInvalidDenominator());
    }

    // 2. Insufficient data
    @Test
    void testInsufficientDataDetected() {
        NormalizedContentMetrics one = sampleItem("v1", "YOUTUBE", 1000L, 50L, 5L, Instant.now(), false);
        var q = quality.assess(List.of(one), Instant.now());
        assertTrue(q.insufficientSample());
        var bundle = diagnosis.diagnose(new CollectedDataset("YOUTUBE", "SAMPLE_DEMO", List.of(one), q, Instant.now()), "RUN-T2");
        assertTrue(bundle.issues().stream().anyMatch(i -> "INSUFFICIENT_SAMPLE".equals(i.problemCategory())));
    }

    // 3. Invalid denominators (null / negative)
    @Test
    void testInvalidDenominatorRejected() {
        assertNull(normalization.calculateEngagementRate(null, 10L, 2L, 0L));
        assertNull(normalization.calculateEngagementRate(-50L, 10L, 2L, 0L));
        var check = validation.verifyEngagementCalculation(null, 10L, 2L, 0L, 12.0);
        assertFalse(check.valid());
    }

    // 4. Zero-view content
    @Test
    void testZeroViewContentAvoidsDivisionByZero() {
        assertNull(normalization.calculateEngagementRate(0L, 15L, 3L, 0L));
        NormalizedContentMetrics z = sampleItem("v-zero", "YOUTUBE", 0L, 10L, 2L, Instant.now(), false);
        assertTrue(z.hasZeroViews());
        var q = quality.assess(List.of(z), Instant.now());
        assertEquals(1, q.zeroViewsCount());
    }

    // 5. Conflicting API results
    @Test
    void testConflictingApiResultsFlagged() {
        Instant now = Instant.now();
        NormalizedContentMetrics a = sampleItem("same-id", "YOUTUBE", 1000L, 50L, 5L, now, false);
        NormalizedContentMetrics b = sampleItem("same-id", "YOUTUBE", 2500L, 50L, 5L, now.minus(10, ChronoUnit.MINUTES), false);
        var q = quality.assess(List.of(a, b), now);
        assertTrue(q.conflictingRecordsCount() > 0);
    }

    // 6. Stale data
    @Test
    void testStaleDataDetected() {
        Instant oldTs = Instant.now().minus(12, ChronoUnit.DAYS);
        NormalizedContentMetrics stale = sampleItem("v-old", "X", 5000L, 200L, 20L, oldTs, false);
        var q = quality.assess(List.of(stale), Instant.now());
        assertEquals(1, q.staleRecordsCount());
    }

    // 7. Incorrect calculations rejected
    @Test
    void testIncorrectCalculationRejected() {
        var check = validation.verifyEngagementCalculation(1000L, 50L, 0L, 0L, 19.5);
        assertFalse(check.valid());
        assertEquals(InsightValidationService.STATUS_CONFLICTING_DATA, check.resolvedStatus());

        var valid = validation.verifyEngagementCalculation(1000L, 50L, 10L, 0L, 6.0);
        assertTrue(valid.valid());
        assertEquals(InsightValidationService.STATUS_VERIFIED, valid.resolvedStatus());
    }

    // 8. Unsupported AI claims rejected (overclaim + private YT metrics without OAuth)
    @Test
    void testUnsupportedAiClaimsRejected() {
        EvidenceRecord ev = buildEv("EV-001", "LAST_28_DAYS", InsightValidationService.STATUS_VERIFIED);
        var causalCheck = validation.validateFinding(
                "Changing the title guarantees 3x growth and proves causation.",
                List.of("EV-001"), Map.of("EV-001", ev),
                InsightValidationService.STATUS_VERIFIED, false, false
        );
        assertFalse(causalCheck.valid());

        var privateCheck = validation.validateFinding(
                "Your viewer demographics and thumbnail CTR dropped sharply.",
                List.of("EV-001"), Map.of("EV-001", ev),
                InsightValidationService.STATUS_VERIFIED, false, false
        );
        assertFalse(privateCheck.valid());
    }

    // 9. Missing evidence references rejected
    @Test
    void testMissingEvidenceReferencesRejected() {
        var emptyRef = validation.validateFinding(
                "Engagement rate is higher than last month.",
                List.of(), Map.of(),
                InsightValidationService.STATUS_VERIFIED, false, false
        );
        assertFalse(emptyRef.valid());

        var badRef = validation.validateFinding(
                "Median views reached 2,450.",
                List.of("EV-999"), Map.of(),
                InsightValidationService.STATUS_VERIFIED, false, false
        );
        assertFalse(badRef.valid());
    }

    // 10. Recommendations without supporting findings / insufficient specificity rejected
    @Test
    void testUnactionableOrUnsupportedRecommendationRejected() {
        EvidenceRecord ev = buildEv("EV-010", "LAST_14_DAYS", InsightValidationService.STATUS_VERIFIED);
        var vague = validation.validateFinding(
                "Post better.",
                List.of("EV-010"), Map.of("EV-010", ev),
                InsightValidationService.STATUS_OBSERVED_PATTERN, true, false
        );
        assertFalse(vague.valid());

        var periodMismatch = validation.validateFinding(
                "Compare these two matched metrics across periods.",
                List.of("EV-A", "EV-B"),
                Map.of(
                        "EV-A", buildEv("EV-A", "LAST_7_DAYS", InsightValidationService.STATUS_VERIFIED),
                        "EV-B", buildEv("EV-B", "LAST_90_DAYS", InsightValidationService.STATUS_VERIFIED)
                ),
                InsightValidationService.STATUS_VERIFIED, false, false
        );
        assertFalse(periodMismatch.valid());
    }

    // 11. Incorrect before-and-after comparisons flagged
    @Test
    void testIncorrectBeforeAfterComparisonFlagged() {
        ExperimentRequest req = new ExperimentRequest();
        req.setPlatform("YOUTUBE");
        req.setProblem("Variance test");
        req.setHypothesis("Opening test may shift views");
        req.setProposedAction("Test concise opening");
        req.setBaselineMetric("views");
        req.setBaselineValue(2000.0);
        req.setMeasurementWindowDays(14);
        req.setPrimarySuccessMetric("views");
        var created = experimentPlanningService.createExperiment(req);

        // Metric mismatch
        OutcomeRequest mismatch = new OutcomeRequest();
        mismatch.setOutcomeMetric("likes");
        mismatch.setOutcomeValue(500.0);
        mismatch.setOutcomeWindowDays(14);
        ExperimentOutcome outMismatch = outcomeEvaluationService.recordOutcome(created.getId(), mismatch);
        assertFalse(outMismatch.isComparisonValid());
        assertEquals("INVALID_COMPARISON", outMismatch.getResultDirection());

        // Valid comparison
        Experiment exp2 = experimentRepository.findById(created.getId()).orElseThrow();
        exp2.setStatus("ACTIVE");
        experimentRepository.save(exp2);

        OutcomeRequest valid = new OutcomeRequest();
        valid.setOutcomeMetric("views");
        valid.setOutcomeValue(2600.0);
        valid.setOutcomeWindowDays(14);
        valid.setRepeatable(true);
        ExperimentOutcome outValid = outcomeEvaluationService.recordOutcome(created.getId(), valid);
        assertTrue(outValid.isComparisonValid());
        assertEquals(30.0, outValid.getPercentDelta());
        assertEquals("POSITIVE_SIGNAL", outValid.getResultDirection());
        assertTrue(outValid.isRepeatable());
        assertFalse(outcomeRepository.findAllByOrderByRecordedAtDesc().isEmpty());
    }

    // 12. Failed / disabled API requests & live REST workflow check
    @Test
    void testIntelligenceApiWorkflowAndInstagramRejection() throws Exception {
        // Instagram blocked
        mockMvc.perform(post("/api/intelligence/run?platform=INSTAGRAM"))
                .andExpect(status().isBadRequest());

        // Full run succeeds
        mockMvc.perform(post("/api/intelligence/run?platform=ALL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.run_id").isNotEmpty())
                .andExpect(jsonPath("$.evidence").isArray())
                .andExpect(jsonPath("$.key_findings").isArray());

        // Latest report & operations
        mockMvc.perform(get("/api/intelligence/reports/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data_coverage").exists());

        mockMvc.perform(get("/api/intelligence/operations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learning_summary").exists());

        // Claim validation endpoint rejects unsupported claim
        mockMvc.perform(post("/api/evidence/validate-claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "statement", "This guarantees 10x reach!",
                                "evidence_ids", List.of("NON_EXISTENT")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false));
    }

    private NormalizedContentMetrics sampleItem(
            String id, String platform, Long views, Long likes, Long comments, Instant retrieved, boolean demo
    ) {
        return new NormalizedContentMetrics(
                id, platform, "video", "Title " + id, "Creator", null, retrieved,
                "YOUTUBE_DATA_API", demo, views, likes, comments, 0L, 1000L, 300,
                normalization.calculateEngagementRate(views, likes, comments, 0L),
                "(likes + comments) / views * 100", "live_success",
                views != null && views == 0L, views == null || views <= 0L
        );
    }

    private EvidenceRecord buildEv(String code, String period, String status) {
        EvidenceRecord ev = new EvidenceRecord();
        ev.setId("id-" + code);
        ev.setEvidenceCode(code);
        ev.setAnalysisRunId("RUN-1");
        ev.setPlatform("YOUTUBE");
        ev.setMetric("median_views");
        ev.setNumericValue(2450.0);
        ev.setSource("YOUTUBE_DATA_API");
        ev.setMeasurementPeriod(period);
        ev.setSampleSize(12);
        ev.setConfidenceLevel("HIGH");
        ev.setStatus(status);
        return ev;
    }
}
