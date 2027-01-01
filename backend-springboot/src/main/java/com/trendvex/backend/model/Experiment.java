package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "growth_experiments")
public class Experiment {

    @Id
    @Column(length = 40, nullable = false)
    private String id;

    @Column(name = "account_id", length = 150)
    private String accountId;

    @Column(length = 32, nullable = false)
    private String platform;

    @Column(name = "recommendation_id", length = 40)
    private String recommendationId;

    @Column(name = "problem_category", length = 80)
    private String problemCategory;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String problem;

    @Column(name = "supporting_evidence_ids_json", columnDefinition = "TEXT")
    private String supportingEvidenceIdsJson;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String hypothesis;

    @Column(name = "proposed_action", columnDefinition = "TEXT", nullable = false)
    private String proposedAction;

    @Column(name = "baseline_metric", length = 120, nullable = false)
    private String baselineMetric;

    @Column(name = "baseline_value")
    private Double baselineValue;

    @Column(name = "baseline_period", length = 64)
    private String baselinePeriod;

    @Column(name = "measurement_window_days", nullable = false)
    private int measurementWindowDays;

    @Column(name = "primary_success_metric", length = 120, nullable = false)
    private String primarySuccessMetric;

    @Column(name = "secondary_metrics_json", columnDefinition = "TEXT")
    private String secondaryMetricsJson;

    @Column(length = 24, nullable = false)
    private String status = "PLANNED"; // PLANNED, ACTIVE, COMPLETED, CANCELLED

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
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
