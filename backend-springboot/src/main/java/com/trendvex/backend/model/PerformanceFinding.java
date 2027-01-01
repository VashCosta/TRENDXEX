package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "performance_findings")
public class PerformanceFinding {

    @Id
    @Column(length = 40, nullable = false)
    private String id;

    @Column(name = "finding_code", length = 32, nullable = false)
    private String findingCode; // e.g., FND-001

    @Column(name = "analysis_run_id", length = 40, nullable = false)
    private String analysisRunId;

    @Column(length = 32, nullable = false)
    private String platform;

    @Column(name = "problem_category", length = 80, nullable = false)
    private String problemCategory;

    @Column(length = 200, nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String symptom;

    @Column(length = 32, nullable = false)
    private String status; // VERIFIED, OBSERVED_PATTERN, HYPOTHESIS, INSUFFICIENT_DATA, UNAVAILABLE, CONFLICTING_DATA

    @Column(length = 24, nullable = false)
    private String confidence; // HIGH, MEDIUM, LOW, NONE

    @Column(name = "evidence_ids_json", columnDefinition = "TEXT")
    private String evidenceIdsJson;

    @Column(name = "possible_explanations_json", columnDefinition = "TEXT")
    private String possibleExplanationsJson;

    @Column(name = "missing_information_json", columnDefinition = "TEXT")
    private String missingInformationJson;

    @Column(name = "measurement_period", length = 64)
    private String measurementPeriod;

    @Column(nullable = false)
    private boolean testable;

    @Column(name = "created_at", nullable = false)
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
