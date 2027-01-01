package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;


import java.time.Instant;

@Document(collection = "experiment_outcomes")
public class ExperimentOutcome {

    @Id
    private String id;
    private String experimentId;
    private String baselineMetric;
    private String outcomeMetric;
    private Double baselineValue;
    private Double outcomeValue;
    private Double absoluteDelta;
    private Double percentDelta;
    private boolean comparisonValid;
    private int outcomeWindowDays;
    private String secondaryResultsJson;
    private String resultDirection; // POSITIVE_SIGNAL, NEGATIVE_SIGNAL, INCONCLUSIVE, INVALID_COMPARISON
    private boolean repeatable;
    private String learningSummary;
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
