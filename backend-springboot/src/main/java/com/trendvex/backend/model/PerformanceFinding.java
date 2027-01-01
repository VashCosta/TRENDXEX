package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;


import java.time.Instant;

@Document(collection = "performance_findings")
public class PerformanceFinding {

    @Id
    private String id;
    private String findingCode; // e.g., FND-001
    private String analysisRunId;
    private String platform;
    private String problemCategory;
    private String title;
    private String symptom;
    private String status; // VERIFIED, OBSERVED_PATTERN, HYPOTHESIS, INSUFFICIENT_DATA, UNAVAILABLE, CONFLICTING_DATA
    private String confidence; // HIGH, MEDIUM, LOW, NONE
    private String evidenceIdsJson;
    private String possibleExplanationsJson;
    private String missingInformationJson;
    private String measurementPeriod;
    private boolean testable;
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFindingCode() { return findingCode; }
    public void setFindingCode(String findingCode) { this.findingCode = findingCode; }

    public String getAnalysisRunId() { return analysisRunId; }
    public void setAnalysisRunId(String analysisRunId) { this.analysisRunId = analysisRunId; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getProblemCategory() { return problemCategory; }
    public void setProblemCategory(String problemCategory) { this.problemCategory = problemCategory; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSymptom() { return symptom; }
    public void setSymptom(String symptom) { this.symptom = symptom; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getConfidence() { return confidence; }
    public void setConfidence(String confidence) { this.confidence = confidence; }

    public String getEvidenceIdsJson() { return evidenceIdsJson; }
    public void setEvidenceIdsJson(String evidenceIdsJson) { this.evidenceIdsJson = evidenceIdsJson; }

    public String getPossibleExplanationsJson() { return possibleExplanationsJson; }
    public void setPossibleExplanationsJson(String possibleExplanationsJson) { this.possibleExplanationsJson = possibleExplanationsJson; }

    public String getMissingInformationJson() { return missingInformationJson; }
    public void setMissingInformationJson(String missingInformationJson) { this.missingInformationJson = missingInformationJson; }

    public String getMeasurementPeriod() { return measurementPeriod; }
    public void setMeasurementPeriod(String measurementPeriod) { this.measurementPeriod = measurementPeriod; }

    public boolean isTestable() { return testable; }
    public void setTestable(boolean testable) { this.testable = testable; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
