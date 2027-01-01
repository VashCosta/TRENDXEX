package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "analysis_jobs")
public class AnalysisJob {

    @Id
    @Column(length = 40, nullable = false)
    private String id;

    @Column(name = "owner_token", length = 64, nullable = false)
    private String ownerToken;

    @Column(name = "owner_user_id", length = 36)
    private String ownerUserId;

    @Column(name = "submitted_url", columnDefinition = "TEXT", nullable = false)
    private String submittedUrl;

    @Column(name = "normalized_url", columnDefinition = "TEXT")
    private String normalizedUrl;

    @Column(length = 32, nullable = false)
    private String platform;

    @Column(name = "content_type", length = 32)
    private String contentType;

    @Column(name = "content_id", length = 120)
    private String contentId;

    @Column(length = 40, nullable = false)
    private String status;

    @Column(name = "current_stage", length = 40, nullable = false)
    private String currentStage;

    @Column(name = "completed_stages_json", columnDefinition = "TEXT")
    private String completedStagesJson;

    @Column(name = "latest_message", columnDefinition = "TEXT")
    private String latestMessage;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @Column(name = "analysis_record_id", length = 40)
    private String analysisRecordId;

    @Column(name = "result_json", columnDefinition = "TEXT")
    private String resultJson;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getOwnerToken() { return ownerToken; }
    public void setOwnerToken(String ownerToken) { this.ownerToken = ownerToken; }

    public String getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(String ownerUserId) { this.ownerUserId = ownerUserId; }

    public String getSubmittedUrl() { return submittedUrl; }
    public void setSubmittedUrl(String submittedUrl) { this.submittedUrl = submittedUrl; }

    public String getNormalizedUrl() { return normalizedUrl; }
    public void setNormalizedUrl(String normalizedUrl) { this.normalizedUrl = normalizedUrl; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public String getContentId() { return contentId; }
    public void setContentId(String contentId) { this.contentId = contentId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCurrentStage() { return currentStage; }
    public void setCurrentStage(String currentStage) { this.currentStage = currentStage; }

    public String getCompletedStagesJson() { return completedStagesJson; }
    public void setCompletedStagesJson(String completedStagesJson) { this.completedStagesJson = completedStagesJson; }

    public String getLatestMessage() { return latestMessage; }
    public void setLatestMessage(String latestMessage) { this.latestMessage = latestMessage; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }

    public String getAnalysisRecordId() { return analysisRecordId; }
    public void setAnalysisRecordId(String analysisRecordId) { this.analysisRecordId = analysisRecordId; }

    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
