package com.trendvex.backend.dto;

import java.util.List;
import java.util.Map;

public class ExperimentResponse {
    private String id;
    private String accountId;
    private String platform;
    private String recommendationId;
    private String problemCategory;
    private String problem;
    private List<String> supportingEvidenceIds;
    private String hypothesis;
    private String proposedAction;
    private String baselineMetric;
    private Double baselineValue;
    private String baselinePeriod;
    private int measurementWindowDays;
    private String primarySuccessMetric;
    private List<String> secondaryMetrics;
    private String status;
    private String createdAt;
    private String startedAt;
    private String completedAt;
    private Map<String, Object> outcome;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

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

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getStartedAt() { return startedAt; }
    public void setStartedAt(String startedAt) { this.startedAt = startedAt; }

    public String getCompletedAt() { return completedAt; }
    public void setCompletedAt(String completedAt) { this.completedAt = completedAt; }

    public Map<String, Object> getOutcome() { return outcome; }
    public void setOutcome(Map<String, Object> outcome) { this.outcome = outcome; }
}
