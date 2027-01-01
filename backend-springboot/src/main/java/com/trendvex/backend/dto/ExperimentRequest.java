package com.trendvex.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public class ExperimentRequest {

    private String accountId;

    @NotBlank(message = "Platform is required.")
    private String platform;

    private String recommendationId;
    private String problemCategory;

    @NotBlank(message = "Problem statement is required.")
    private String problem;

    private List<String> supportingEvidenceIds;

    @NotBlank(message = "Hypothesis is required.")
    private String hypothesis;

    @NotBlank(message = "Proposed action is required.")
    private String proposedAction;

    @NotBlank(message = "Baseline metric is required.")
    private String baselineMetric;

    private Double baselineValue;
    private String baselinePeriod;

    @Min(1)
    @Max(180)
    private int measurementWindowDays = 14;

    @NotBlank(message = "Primary success metric is required.")
    private String primarySuccessMetric;

    private List<String> secondaryMetrics;

    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getRecommendationId() { return recommendationId; }
    public void setRecommendationId(String recommendationId) { this.recommendationId = recommendationId; }

    public String getProblemCategory() { return problemCategory; }
    public void setProblemCategory(String problemCategory) { this.problemCategory = problemCategory; }

    public String getProblem() { return problem; }
    public void setProblem(String problem) { this.problem = problem; }

    public List<String> getSupportingEvidenceIds() { return supportingEvidenceIds; }
    public void setSupportingEvidenceIds(List<String> supportingEvidenceIds) { this.supportingEvidenceIds = supportingEvidenceIds; }

    public String getHypothesis() { return hypothesis; }
    public void setHypothesis(String hypothesis) { this.hypothesis = hypothesis; }

    public String getProposedAction() { return proposedAction; }
    public void setProposedAction(String proposedAction) { this.proposedAction = proposedAction; }

    public String getBaselineMetric() { return baselineMetric; }
    public void setBaselineMetric(String baselineMetric) { this.baselineMetric = baselineMetric; }

    public Double getBaselineValue() { return baselineValue; }
    public void setBaselineValue(Double baselineValue) { this.baselineValue = baselineValue; }

    public String getBaselinePeriod() { return baselinePeriod; }
    public void setBaselinePeriod(String baselinePeriod) { this.baselinePeriod = baselinePeriod; }

    public int getMeasurementWindowDays() { return measurementWindowDays; }
    public void setMeasurementWindowDays(int measurementWindowDays) { this.measurementWindowDays = measurementWindowDays; }

    public String getPrimarySuccessMetric() { return primarySuccessMetric; }
    public void setPrimarySuccessMetric(String primarySuccessMetric) { this.primarySuccessMetric = primarySuccessMetric; }

    public List<String> getSecondaryMetrics() { return secondaryMetrics; }
    public void setSecondaryMetrics(List<String> secondaryMetrics) { this.secondaryMetrics = secondaryMetrics; }
}
