package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "intelligence_recommendations")
public class Recommendation {

    @Id
    @Column(length = 40, nullable = false)
    private String id;

    @Column(name = "analysis_run_id", length = 40, nullable = false)
    private String analysisRunId;

    @Column(name = "finding_id", length = 40, nullable = false)
    private String findingId;

    @Column(length = 32, nullable = false)
    private String platform;

    @Column(name = "problem_category", length = 80, nullable = false)
    private String problemCategory;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String action;

    @Column(name = "why_test", columnDefinition = "TEXT", nullable = false)
    private String whyTest;

    @Column(name = "how_to_implement", columnDefinition = "TEXT", nullable = false)
    private String howToImplement;

    @Column(name = "primary_metric", length = 120, nullable = false)
    private String primaryMetric;

    @Column(name = "secondary_metrics", length = 240)
    private String secondaryMetrics;

    @Column(name = "evaluation_window", length = 64, nullable = false)
    private String evaluationWindow;

    @Column(name = "evidence_ids_json", columnDefinition = "TEXT")
    private String evidenceIdsJson;

    @Column(name = "evidence_strength", length = 24, nullable = false)
    private String evidenceStrength;

    @Column(name = "relevance_score", nullable = false)
    private double relevanceScore;

    @Column(name = "priority_score", nullable = false)
    private double priorityScore;

    @Column(name = "learning_adjustment_note", columnDefinition = "TEXT")
    private String learningAdjustmentNote;

    @Column(length = 24, nullable = false)
    private String status = "PENDING"; // PENDING, ACCEPTED, REJECTED

    @Column(name = "feedback_notes", columnDefinition = "TEXT")
    private String feedbackNotes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAnalysisRunId() { return analysisRunId; }
    public void setAnalysisRunId(String analysisRunId) { this.analysisRunId = analysisRunId; }

    public String getFindingId() { return findingId; }
    public void setFindingId(String findingId) { this.findingId = findingId; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getProblemCategory() { return problemCategory; }
    public void setProblemCategory(String problemCategory) { this.problemCategory = problemCategory; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getWhyTest() { return whyTest; }
    public void setWhyTest(String whyTest) { this.whyTest = whyTest; }

    public String getHowToImplement() { return howToImplement; }
    public void setHowToImplement(String howToImplement) { this.howToImplement = howToImplement; }

    public String getPrimaryMetric() { return primaryMetric; }
    public void setPrimaryMetric(String primaryMetric) { this.primaryMetric = primaryMetric; }

    public String getSecondaryMetrics() { return secondaryMetrics; }
    public void setSecondaryMetrics(String secondaryMetrics) { this.secondaryMetrics = secondaryMetrics; }

    public String getEvaluationWindow() { return evaluationWindow; }
    public void setEvaluationWindow(String evaluationWindow) { this.evaluationWindow = evaluationWindow; }

    public String getEvidenceIdsJson() { return evidenceIdsJson; }
    public void setEvidenceIdsJson(String evidenceIdsJson) { this.evidenceIdsJson = evidenceIdsJson; }

    public String getEvidenceStrength() { return evidenceStrength; }
    public void setEvidenceStrength(String evidenceStrength) { this.evidenceStrength = evidenceStrength; }

    public double getRelevanceScore() { return relevanceScore; }
    public void setRelevanceScore(double relevanceScore) { this.relevanceScore = relevanceScore; }

    public double getPriorityScore() { return priorityScore; }
    public void setPriorityScore(double priorityScore) { this.priorityScore = priorityScore; }

    public String getLearningAdjustmentNote() { return learningAdjustmentNote; }
    public void setLearningAdjustmentNote(String learningAdjustmentNote) { this.learningAdjustmentNote = learningAdjustmentNote; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getFeedbackNotes() { return feedbackNotes; }
    public void setFeedbackNotes(String feedbackNotes) { this.feedbackNotes = feedbackNotes; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
