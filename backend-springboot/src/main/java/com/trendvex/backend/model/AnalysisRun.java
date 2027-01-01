package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;


import java.time.Instant;

@Document(collection = "analysis_runs")
public class AnalysisRun {

    @Id
    private String id;
    private String platform;
    private String accountId;
    private String status; // COMPLETED, COMPLETED_WITH_WARNINGS, INSUFFICIENT_DATA, FAILED
    private String sourceMode; // LIVE_API, MIXED, SAMPLE_DEMO, UNAVAILABLE
    private int recordsCollected;
    private int evidenceCount;
    private int findingsCount;
    private int recommendationsCount;
    private int rejectedInsightsCount;
    private int staleRecordsCount;
    private int conflictingRecordsCount;
    private String validationNotesJson;
    private String dataCoverageSummary;
    private String nextEvaluationDate;
    private Instant startedAt = Instant.now();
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
