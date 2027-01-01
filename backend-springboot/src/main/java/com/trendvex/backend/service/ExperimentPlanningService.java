package com.trendvex.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.dto.ExperimentRequest;
import com.trendvex.backend.dto.ExperimentResponse;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.Experiment;
import com.trendvex.backend.model.ExperimentOutcome;
import com.trendvex.backend.repository.ExperimentOutcomeRepository;
import com.trendvex.backend.repository.ExperimentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class ExperimentPlanningService {

    private final ExperimentRepository experimentRepository;
    private final ExperimentOutcomeRepository outcomeRepository;
    private final ObjectMapper objectMapper;

    public ExperimentPlanningService(
            ExperimentRepository experimentRepository,
            ExperimentOutcomeRepository outcomeRepository,
            ObjectMapper objectMapper
    ) {
        this.experimentRepository = experimentRepository;
        this.outcomeRepository = outcomeRepository;
        this.objectMapper = objectMapper;
    }

    public ExperimentResponse createExperiment(ExperimentRequest req) {
        String platform = req.getPlatform().trim().toUpperCase(Locale.ROOT);
        if ("INSTAGRAM".equals(platform)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Instagram experiments are disabled. Use YOUTUBE or X.");
        }

        Experiment exp = new Experiment();
        exp.setId("EXP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        exp.setAccountId(req.getAccountId() != null ? req.getAccountId().trim() : "Workspace Account");
        exp.setPlatform(platform);
        exp.setRecommendationId(req.getRecommendationId());
        exp.setProblemCategory(req.getProblemCategory() != null ? req.getProblemCategory() : "CUSTOM_TEST");
        exp.setProblem(req.getProblem().trim());
        exp.setHypothesis(req.getHypothesis().trim());
        exp.setProposedAction(req.getProposedAction().trim());
        exp.setBaselineMetric(req.getBaselineMetric().trim());
        exp.setBaselineValue(req.getBaselineValue());
        exp.setBaselinePeriod(req.getBaselinePeriod() != null ? req.getBaselinePeriod() : "PRIOR_BASELINE");
        exp.setMeasurementWindowDays(req.getMeasurementWindowDays());
        exp.setPrimarySuccessMetric(req.getPrimarySuccessMetric().trim());
        exp.setStatus("PLANNED");
        exp.setCreatedAt(Instant.now());

        try {
            exp.setSupportingEvidenceIdsJson(objectMapper.writeValueAsString(
                    req.getSupportingEvidenceIds() != null ? req.getSupportingEvidenceIds() : List.of()));
            exp.setSecondaryMetricsJson(objectMapper.writeValueAsString(
                    req.getSecondaryMetrics() != null ? req.getSecondaryMetrics() : List.of()));
        } catch (Exception ignored) {
            exp.setSupportingEvidenceIdsJson("[]");
            exp.setSecondaryMetricsJson("[]");
        }

        experimentRepository.save(exp);
        return toResponse(exp);
    }

    public ExperimentResponse startExperiment(String id) {
        Experiment exp = experimentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Experiment not found: " + id));
        exp.setStatus("ACTIVE");
        exp.setStartedAt(Instant.now());
        experimentRepository.save(exp);
        return toResponse(exp);
    }

    public List<ExperimentResponse> listExperiments() {
        return experimentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    public ExperimentResponse toResponse(Experiment exp) {
        ExperimentResponse res = new ExperimentResponse();
        res.setId(exp.getId());
        res.setAccountId(exp.getAccountId());
        res.setPlatform(exp.getPlatform());
        res.setRecommendationId(exp.getRecommendationId());
        res.setProblemCategory(exp.getProblemCategory());
        res.setProblem(exp.getProblem());
        res.setSupportingEvidenceIds(parseList(exp.getSupportingEvidenceIdsJson()));
        res.setHypothesis(exp.getHypothesis());
        res.setProposedAction(exp.getProposedAction());
        res.setBaselineMetric(exp.getBaselineMetric());
        res.setBaselineValue(exp.getBaselineValue());
        res.setBaselinePeriod(exp.getBaselinePeriod());
        res.setMeasurementWindowDays(exp.getMeasurementWindowDays());
        res.setPrimarySuccessMetric(exp.getPrimarySuccessMetric());
        res.setSecondaryMetrics(parseList(exp.getSecondaryMetricsJson()));
        res.setStatus(exp.getStatus());
        res.setCreatedAt(exp.getCreatedAt() != null ? exp.getCreatedAt().toString() : null);
        res.setStartedAt(exp.getStartedAt() != null ? exp.getStartedAt().toString() : null);
        res.setCompletedAt(exp.getCompletedAt() != null ? exp.getCompletedAt().toString() : null);

        outcomeRepository.findFirstByExperimentIdOrderByRecordedAtDesc(exp.getId()).ifPresent(o -> res.setOutcome(outcomeToMap(o)));
        return res;
    }

    private Map<String, Object> outcomeToMap(ExperimentOutcome o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("baseline_metric", o.getBaselineMetric());
        m.put("outcome_metric", o.getOutcomeMetric());
        m.put("baseline_value", o.getBaselineValue());
        m.put("outcome_value", o.getOutcomeValue());
        m.put("absolute_delta", o.getAbsoluteDelta());
        m.put("percent_delta", o.getPercentDelta());
        m.put("comparison_valid", o.isComparisonValid());
        m.put("outcome_window_days", o.getOutcomeWindowDays());
        m.put("result_direction", o.getResultDirection());
        m.put("repeatable", o.isRepeatable());
        m.put("learning_summary", o.getLearningSummary());
        m.put("recorded_at", o.getRecordedAt() != null ? o.getRecordedAt().toString() : null);
        return m;
    }

    private List<String> parseList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (Exception e) {
            return List.of();
        }
    }
}
