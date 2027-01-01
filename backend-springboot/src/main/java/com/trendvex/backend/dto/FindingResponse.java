package com.trendvex.backend.dto;

import java.util.List;

public class FindingResponse {
    private String id;
    private String findingCode;
    private String platform;
    private String problemCategory;
    private String title;
    private String symptom;
    private String status;
    private String confidence;
    private List<String> evidenceIds;
    private List<String> possibleExplanations;
    private List<String> missingInformation;
    private String measurementPeriod;
    private boolean testable;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFindingCode() { return findingCode; }
    public void setFindingCode(String findingCode) { this.findingCode = findingCode; }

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

    public List<String> getEvidenceIds() { return evidenceIds; }
    public void setEvidenceIds(List<String> evidenceIds) { this.evidenceIds = evidenceIds; }

    public List<String> getPossibleExplanations() { return possibleExplanations; }
    public void setPossibleExplanations(List<String> possibleExplanations) { this.possibleExplanations = possibleExplanations; }

    public List<String> getMissingInformation() { return missingInformation; }
    public void setMissingInformation(List<String> missingInformation) { this.missingInformation = missingInformation; }

    public String getMeasurementPeriod() { return measurementPeriod; }
    public void setMeasurementPeriod(String measurementPeriod) { this.measurementPeriod = measurementPeriod; }

    public boolean isTestable() { return testable; }
    public void setTestable(boolean testable) { this.testable = testable; }
}
