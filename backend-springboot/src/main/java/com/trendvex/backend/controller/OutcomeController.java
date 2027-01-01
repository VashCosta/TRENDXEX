package com.trendvex.backend.controller;

import com.trendvex.backend.dto.OutcomeRequest;
import com.trendvex.backend.model.ExperimentOutcome;
import com.trendvex.backend.service.OutcomeEvaluationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class OutcomeController {

    private final OutcomeEvaluationService outcomeService;

    public OutcomeController(OutcomeEvaluationService outcomeService) {
        this.outcomeService = outcomeService;
    }

    @PostMapping("/experiments/{id}/outcome")
    public Map<String, Object> recordOutcome(
            @PathVariable("id") String id,
            @Valid @RequestBody OutcomeRequest request
    ) {
        ExperimentOutcome o = outcomeService.recordOutcome(id, request);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", o.getId());
        out.put("experiment_id", o.getExperimentId());
        out.put("baseline_metric", o.getBaselineMetric());
        out.put("outcome_metric", o.getOutcomeMetric());
        out.put("baseline_value", o.getBaselineValue());
        out.put("outcome_value", o.getOutcomeValue());
        out.put("absolute_delta", o.getAbsoluteDelta());
        out.put("percent_delta", o.getPercentDelta());
        out.put("comparison_valid", o.isComparisonValid());
        out.put("outcome_window_days", o.getOutcomeWindowDays());
        out.put("result_direction", o.getResultDirection());
        out.put("repeatable", o.isRepeatable());
        out.put("learning_summary", o.getLearningSummary());
        out.put("recorded_at", o.getRecordedAt() != null ? o.getRecordedAt().toString() : null);
        return out;
    }

    @GetMapping("/outcomes/learning")
    public Map<String, Object> getLearningSummary() {
        return outcomeService.getLearningSummary();
    }
}
