package com.trendvex.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public class OutcomeRequest {

    @NotBlank(message = "Outcome metric is required.")
    private String outcomeMetric;

    @NotNull(message = "Outcome value is required.")
    private Double outcomeValue;

    @Min(1)
    @Max(180)
    private int outcomeWindowDays = 14;

    private Map<String, Object> secondaryResults;
    private boolean repeatable;
    private String notes;

    public String getOutcomeMetric() { return outcomeMetric; }
    public void setOutcomeMetric(String outcomeMetric) { this.outcomeMetric = outcomeMetric; }

    public Double getOutcomeValue() { return outcomeValue; }
    public void setOutcomeValue(Double outcomeValue) { this.outcomeValue = outcomeValue; }

    public int getOutcomeWindowDays() { return outcomeWindowDays; }
    public void setOutcomeWindowDays(int outcomeWindowDays) { this.outcomeWindowDays = outcomeWindowDays; }

    public Map<String, Object> getSecondaryResults() { return secondaryResults; }
    public void setSecondaryResults(Map<String, Object> secondaryResults) { this.secondaryResults = secondaryResults; }

    public boolean isRepeatable() { return repeatable; }
    public void setRepeatable(boolean repeatable) { this.repeatable = repeatable; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
