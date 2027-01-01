package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;


import java.time.Instant;

@Document(collection = "evidence_records")
public class EvidenceRecord {

    @Id
    private String id;
    private String evidenceCode; // e.g., EV-001
    private String analysisRunId;
    private String platform; // YOUTUBE, X
    private String metric;
    private Double numericValue;
    private String textValue;
    private String sourceApiField;
    private String source; // YOUTUBE_DATA_API, X_API_V2, SAMPLE_DATASET, etc.
    private Instant retrievedAt = Instant.now();
    private String measurementPeriod;
    private int sampleSize;
    private String calculationMethod;
    private String comparisonBaseline;
    private String confidenceLevel; // HIGH, MEDIUM, LOW, NONE
    private String status; // VERIFIED, OBSERVED_PATTERN, HYPOTHESIS, INSUFFICIENT_DATA, UNAVAILABLE, CONFLICTING_DATA
    private boolean demo;
    private String notes;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getEvidenceCode() { return evidenceCode; }
    public void setEvidenceCode(String evidenceCode) { this.evidenceCode = evidenceCode; }

    public String getAnalysisRunId() { return analysisRunId; }
    public void setAnalysisRunId(String analysisRunId) { this.analysisRunId = analysisRunId; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getMetric() { return metric; }
    public void setMetric(String metric) { this.metric = metric; }

    public Double getNumericValue() { return numericValue; }
    public void setNumericValue(Double numericValue) { this.numericValue = numericValue; }

    public String getTextValue() { return textValue; }
    public void setTextValue(String textValue) { this.textValue = textValue; }

    public String getSourceApiField() { return sourceApiField; }
    public void setSourceApiField(String sourceApiField) { this.sourceApiField = sourceApiField; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public Instant getRetrievedAt() { return retrievedAt; }
    public void setRetrievedAt(Instant retrievedAt) { this.retrievedAt = retrievedAt; }

    public String getMeasurementPeriod() { return measurementPeriod; }
    public void setMeasurementPeriod(String measurementPeriod) { this.measurementPeriod = measurementPeriod; }

    public int getSampleSize() { return sampleSize; }
    public void setSampleSize(int sampleSize) { this.sampleSize = sampleSize; }

    public String getCalculationMethod() { return calculationMethod; }
    public void setCalculationMethod(String calculationMethod) { this.calculationMethod = calculationMethod; }

    public String getComparisonBaseline() { return comparisonBaseline; }
    public void setComparisonBaseline(String comparisonBaseline) { this.comparisonBaseline = comparisonBaseline; }

    public String getConfidenceLevel() { return confidenceLevel; }
    public void setConfidenceLevel(String confidenceLevel) { this.confidenceLevel = confidenceLevel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isDemo() { return demo; }
    public void setDemo(boolean demo) { this.demo = demo; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
