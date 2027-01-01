package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;


import java.time.Instant;

@Document(collection = "growth_experiments")
public class Experiment {

    @Id
    private String id;
    private String accountId;
    private String platform;
    private String recommendationId;
    private String problemCategory;
    private String problem;
    private String supportingEvidenceIdsJson;
    private String hypothesis;
    private String proposedAction;
    private String baselineMetric;
    private Double baselineValue;
    private String baselinePeriod;
    private int measurementWindowDays;
    private String primarySuccessMetric;
    private String secondaryMetricsJson;
    private String status = "PLANNED"; // PLANNED, ACTIVE, COMPLETED, CANCELLED
    private Instant createdAt = Instant.now();
    private Instant startedAt;
    private Instant completedAt;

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

    public String getSupportingEvidenceIdsJson() { return supportingEvidenceIdsJson; }
    public void setSupportingEvidenceIdsJson(String supportingEvidenceIdsJson) { this.supportingEvidenceIdsJson = supportingEvidenceIdsJson; }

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

    public String getSecondaryMetricsJson() { return secondaryMetricsJson; }
    public void setSecondaryMetricsJson(String secondaryMetricsJson) { this.secondaryMetricsJson = secondaryMetricsJson; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
