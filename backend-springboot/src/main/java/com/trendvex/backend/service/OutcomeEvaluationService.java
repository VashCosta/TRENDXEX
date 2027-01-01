package com.trendvex.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.dto.OutcomeRequest;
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
import java.util.Map;
import java.util.UUID;

@Service
public class OutcomeEvaluationService {

    public record LearningAdjustment(double priorityDelta, String note, int completedExperiments) {}

    private final ExperimentRepository experimentRepository;
    private final ExperimentOutcomeRepository outcomeRepository;
    private final ObjectMapper objectMapper;

    public OutcomeEvaluationService(
            ExperimentRepository experimentRepository,
            ExperimentOutcomeRepository outcomeRepository,
            ObjectMapper objectMapper
    ) {
        this.experimentRepository = experimentRepository;
        this.outcomeRepository = outcomeRepository;
        this.objectMapper = objectMapper;
    }

    public ExperimentOutcome recordOutcome(String experimentId, OutcomeRequest req) {
        Experiment exp = experimentRepository.findById(experimentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Experiment not found: " + experimentId));

        boolean metricsMatch = exp.getBaselineMetric().equalsIgnoreCase(req.getOutcomeMetric().trim());
        boolean hasValidBaseline = exp.getBaselineValue() != null && exp.getBaselineValue() > 0;
        boolean windowCompatible = Math.abs(exp.getMeasurementWindowDays() - req.getOutcomeWindowDays()) <= 7;

        boolean comparisonValid = metricsMatch && hasValidBaseline && windowCompatible;

        Double absDelta = null;
        Double pctDelta = null;
        String direction;
        String summary;

        if (!metricsMatch) {
            direction = "INVALID_COMPARISON";
            summary = "Invalid before-and-after comparison: baseline metric '" + exp.getBaselineMetric() +
                    "' does not match outcome metric '" + req.getOutcomeMetric() + "'.";
        } else if (!hasValidBaseline) {
            direction = "INCONCLUSIVE";
            summary = "Baseline value is unavailable or zero; percentage change cannot be calculated reliably.";
        } else if (!windowCompatible) {
            direction = "INVALID_COMPARISON";
            summary = "Incompatible measurement windows: planned " + exp.getMeasurementWindowDays() +
                    "d vs recorded " + req.getOutcomeWindowDays() + "d.";
        } else {
            absDelta = round2(req.getOutcomeValue() - exp.getBaselineValue());
            pctDelta = round2((absDelta / exp.getBaselineValue()) * 100.0);
            if (pctDelta >= 5.0) {
                direction = "POSITIVE_SIGNAL";
                summary = "Observed +" + pctDelta + "% change versus baseline (" + exp.getBaselineValue() + " -> " + req.getOutcomeValue() +
                        "). Correlation observed; repeat testing is advised before treating as repeatable.";
            } else if (pctDelta <= -5.0) {
                direction = "NEGATIVE_SIGNAL";
                summary = "Observed " + pctDelta + "% change versus baseline (" + exp.getBaselineValue() + " -> " + req.getOutcomeValue() +
                        "). Consider adjusting hypothesis or testing a different lever.";
            } else {
                direction = "INCONCLUSIVE";
                summary = "Observed " + pctDelta + "% shift within noise band (-5% to +5%). Sample may be inconclusive.";
            }
        }

        if (req.getNotes() != null && !req.getNotes().isBlank()) {
            summary = summary + " Notes: " + req.getNotes().trim();
        }

        ExperimentOutcome outcome = new ExperimentOutcome();
        outcome.setId(UUID.randomUUID().toString());
        outcome.setExperimentId(exp.getId());
        outcome.setBaselineMetric(exp.getBaselineMetric());
        outcome.setOutcomeMetric(req.getOutcomeMetric().trim());
        outcome.setBaselineValue(exp.getBaselineValue());
        outcome.setOutcomeValue(req.getOutcomeValue());
        outcome.setAbsoluteDelta(absDelta);
        outcome.setPercentDelta(pctDelta);
        outcome.setComparisonValid(comparisonValid);
        outcome.setOutcomeWindowDays(req.getOutcomeWindowDays());
        outcome.setResultDirection(direction);
        outcome.setRepeatable(comparisonValid && req.isRepeatable() && "POSITIVE_SIGNAL".equals(direction));
        outcome.setLearningSummary(summary);
        outcome.setRecordedAt(Instant.now());
        try {
            outcome.setSecondaryResultsJson(
                    req.getSecondaryResults() != null ? objectMapper.writeValueAsString(req.getSecondaryResults()) : "{}"
            );
        } catch (Exception ignored) {
            outcome.setSecondaryResultsJson("{}");
        }

        exp.setStatus("COMPLETED");
        exp.setCompletedAt(Instant.now());
        experimentRepository.save(exp);

        return outcomeRepository.save(outcome);
    }

    public LearningAdjustment getLearningAdjustment(String problemCategory) {
        List<Experiment> prior = experimentRepository.findByProblemCategory(problemCategory);
        int positives = 0;
        int negatives = 0;
        int validCount = 0;

        for (Experiment exp : prior) {
            var opt = outcomeRepository.findFirstByExperimentIdOrderByRecordedAtDesc(exp.getId());
            if (opt.isPresent() && opt.get().isComparisonValid()) {
                validCount++;
                String dir = opt.get().getResultDirection();
                if ("POSITIVE_SIGNAL".equals(dir)) positives++;
                else if ("NEGATIVE_SIGNAL".equals(dir)) negatives++;
            }
        }

        if (validCount == 0) {
            return new LearningAdjustment(0.0, "No completed experiment outcomes yet for this category.", 0);
        }

        double delta = (positives * 8.0) - (negatives * 6.0);
        String note = "Adaptive weighting from " + validCount + " completed valid test(s) (" +
                positives + " positive signal, " + negatives + " negative signal). Correlation is not proof of causation.";
        return new LearningAdjustment(delta, note, validCount);
    }

    public Map<String, Object> getLearningSummary() {
        List<Experiment> allExp = experimentRepository.findAllByOrderByCreatedAtDesc();
        List<ExperimentOutcome> allOutcomes = outcomeRepository.findAllByOrderByRecordedAtDesc();
        long positive = allOutcomes.stream().filter(o -> "POSITIVE_SIGNAL".equals(o.getResultDirection())).count();
        long negative = allOutcomes.stream().filter(o -> "NEGATIVE_SIGNAL".equals(o.getResultDirection())).count();
        long invalid = allOutcomes.stream().filter(o -> "INVALID_COMPARISON".equals(o.getResultDirection())).count();
        long repeatable = allOutcomes.stream().filter(ExperimentOutcome::isRepeatable).count();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total_experiments", allExp.size());
        summary.put("active_experiments", allExp.stream().filter(e -> "ACTIVE".equals(e.getStatus())).count());
        summary.put("completed_experiments", allExp.stream().filter(e -> "COMPLETED".equals(e.getStatus())).count());
        summary.put("positive_signals", positive);
        summary.put("negative_signals", negative);
        summary.put("invalid_comparisons_flagged", invalid);
        summary.put("repeatable_patterns", repeatable);
        summary.put("methodology_note", "Adaptive learning adjusts future recommendation priority using observed experiment deltas without claiming proven causal certainty.");
        return summary;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
