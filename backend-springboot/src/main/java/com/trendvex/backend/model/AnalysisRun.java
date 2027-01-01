package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "analysis_runs")
public class AnalysisRun {

    @Id
    @Column(length = 40, nullable = false)
    private String id;

    @Column(length = 40, nullable = false)
    private String platform;

    @Column(name = "account_id", length = 150)
    private String accountId;

    @Column(length = 40, nullable = false)
    private String status; // COMPLETED, COMPLETED_WITH_WARNINGS, INSUFFICIENT_DATA, FAILED

    @Column(name = "source_mode", length = 50, nullable = false)
    private String sourceMode; // LIVE_API, MIXED, SAMPLE_DEMO, UNAVAILABLE

    @Column(name = "records_collected", nullable = false)
    private int recordsCollected;

    @Column(name = "evidence_count", nullable = false)
    private int evidenceCount;

    @Column(name = "findings_count", nullable = false)
    private int findingsCount;

    @Column(name = "recommendations_count", nullable = false)
    private int recommendationsCount;

    @Column(name = "rejected_insights_count", nullable = false)
    private int rejectedInsightsCount;

    @Column(name = "stale_records_count", nullable = false)
    private int staleRecordsCount;

    @Column(name = "conflicting_records_count", nullable = false)
    private int conflictingRecordsCount;

    @Column(name = "validation_notes_json", columnDefinition = "TEXT")
    private String validationNotesJson;

    @Column(name = "data_coverage_summary", columnDefinition = "TEXT")
    private String dataCoverageSummary;

    @Column(name = "next_evaluation_date", length = 40)
    private String nextEvaluationDate;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSourceMode() { return sourceMode; }
    public void setSourceMode(String sourceMode) { this.sourceMode = sourceMode; }

    public int getRecordsCollected() { return recordsCollected; }
    public void setRecordsCollected(int recordsCollected) { this.recordsCollected = recordsCollected; }

    public int getEvidenceCount() { return evidenceCount; }
    public void setEvidenceCount(int evidenceCount) { this.evidenceCount = evidenceCount; }

    public int getFindingsCount() { return findingsCount; }
    public void setFindingsCount(int findingsCount) { this.findingsCount = findingsCount; }

    public int getRecommendationsCount() { return recommendationsCount; }
    public void setRecommendationsCount(int recommendationsCount) { this.recommendationsCount = recommendationsCount; }

    public int getRejectedInsightsCount() { return rejectedInsightsCount; }
    public void setRejectedInsightsCount(int rejectedInsightsCount) { this.rejectedInsightsCount = rejectedInsightsCount; }

    public int getStaleRecordsCount() { return staleRecordsCount; }
    public void setStaleRecordsCount(int staleRecordsCount) { this.staleRecordsCount = staleRecordsCount; }

    public int getConflictingRecordsCount() { return conflictingRecordsCount; }
    public void setConflictingRecordsCount(int conflictingRecordsCount) { this.conflictingRecordsCount = conflictingRecordsCount; }

    public String getValidationNotesJson() { return validationNotesJson; }
    public void setValidationNotesJson(String validationNotesJson) { this.validationNotesJson = validationNotesJson; }

    public String getDataCoverageSummary() { return dataCoverageSummary; }
    public void setDataCoverageSummary(String dataCoverageSummary) { this.dataCoverageSummary = dataCoverageSummary; }

    public String getNextEvaluationDate() { return nextEvaluationDate; }
    public void setNextEvaluationDate(String nextEvaluationDate) { this.nextEvaluationDate = nextEvaluationDate; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
