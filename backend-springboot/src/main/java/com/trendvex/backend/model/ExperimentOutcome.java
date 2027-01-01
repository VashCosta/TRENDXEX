package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "experiment_outcomes")
public class ExperimentOutcome {

    @Id
    @Column(length = 40, nullable = false)
    private String id;

    @Column(name = "experiment_id", length = 40, nullable = false)
    private String experimentId;

    @Column(name = "baseline_metric", length = 120, nullable = false)
    private String baselineMetric;

    @Column(name = "outcome_metric", length = 120, nullable = false)
    private String outcomeMetric;

    @Column(name = "baseline_value")
    private Double baselineValue;

    @Column(name = "outcome_value", nullable = false)
    private Double outcomeValue;

    @Column(name = "absolute_delta")
    private Double absoluteDelta;

    @Column(name = "percent_delta")
    private Double percentDelta;

    @Column(name = "comparison_valid", nullable = false)
    private boolean comparisonValid;

    @Column(name = "outcome_window_days", nullable = false)
    private int outcomeWindowDays;

    @Column(name = "secondary_results_json", columnDefinition = "TEXT")
    private String secondaryResultsJson;

    @Column(length = 32, nullable = false)
    private String resultDirection; // POSITIVE_SIGNAL, NEGATIVE_SIGNAL, INCONCLUSIVE, INVALID_COMPARISON

    @Column(nullable = false)
    private boolean repeatable;

    @Column(name = "learning_summary", columnDefinition = "TEXT", nullable = false)
    private String learningSummary;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getExperimentId() { return experimentId; }
    public void setExperimentId(String experimentId) { this.experimentId = experimentId; }

    public String getBaselineMetric() { return baselineMetric; }
    public void setBaselineMetric(String baselineMetric) { this.baselineMetric = baselineMetric; }

    public String getOutcomeMetric() { return outcomeMetric; }
    public void setOutcomeMetric(String outcomeMetric) { this.outcomeMetric = outcomeMetric; }

    public Double getBaselineValue() { return baselineValue; }
    public void setBaselineValue(Double baselineValue) { this.baselineValue = baselineValue; }

    public Double getOutcomeValue() { return outcomeValue; }
    public void setOutcomeValue(Double outcomeValue) { this.outcomeValue = outcomeValue; }

    public Double getAbsoluteDelta() { return absoluteDelta; }
    public void setAbsoluteDelta(Double absoluteDelta) { this.absoluteDelta = absoluteDelta; }

    public Double getPercentDelta() { return percentDelta; }
    public void setPercentDelta(Double percentDelta) { this.percentDelta = percentDelta; }

    public boolean isComparisonValid() { return comparisonValid; }
    public void setComparisonValid(boolean comparisonValid) { this.comparisonValid = comparisonValid; }

    public int getOutcomeWindowDays() { return outcomeWindowDays; }
    public void setOutcomeWindowDays(int outcomeWindowDays) { this.outcomeWindowDays = outcomeWindowDays; }

    public String getSecondaryResultsJson() { return secondaryResultsJson; }
    public void setSecondaryResultsJson(String secondaryResultsJson) { this.secondaryResultsJson = secondaryResultsJson; }

    public String getResultDirection() { return resultDirection; }
    public void setResultDirection(String resultDirection) { this.resultDirection = resultDirection; }

    public boolean isRepeatable() { return repeatable; }
    public void setRepeatable(boolean repeatable) { this.repeatable = repeatable; }

    public String getLearningSummary() { return learningSummary; }
    public void setLearningSummary(String learningSummary) { this.learningSummary = learningSummary; }

    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
}
