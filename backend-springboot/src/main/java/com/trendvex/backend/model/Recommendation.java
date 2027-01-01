package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;


import java.time.Instant;

@Document(collection = "intelligence_recommendations")
public class Recommendation {

    @Id
    private String id;
    private String analysisRunId;
    private String findingId;
    private String platform;
    private String problemCategory;
    private String action;
    private String whyTest;
    private String howToImplement;
    private String primaryMetric;
    private String secondaryMetrics;
    private String evaluationWindow;
    private String evidenceIdsJson;
    private String evidenceStrength;
    private double relevanceScore;
    private double priorityScore;
    private String learningAdjustmentNote;
    private String status = "PENDING"; // PENDING, ACCEPTED, REJECTED
    private String feedbackNotes;
    private Instant createdAt = Instant.now();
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
