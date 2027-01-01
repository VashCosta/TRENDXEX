package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "evidence_records")
public class EvidenceRecord {

    @Id
    @Column(length = 64, nullable = false)
    private String id;

    @Column(name = "evidence_code", length = 32, nullable = false)
    private String evidenceCode; // e.g., EV-001

    @Column(name = "analysis_run_id", length = 40, nullable = false)
    private String analysisRunId;

    @Column(length = 32, nullable = false)
    private String platform; // YOUTUBE, X

    @Column(length = 120, nullable = false)
    private String metric;

    @Column(name = "numeric_value")
    private Double numericValue;

    @Column(name = "text_value", columnDefinition = "TEXT")
    private String textValue;

    @Column(name = "source_api_field", length = 150)
    private String sourceApiField;

    @Column(length = 120, nullable = false)
    private String source; // YOUTUBE_DATA_API, X_API_V2, SAMPLE_DATASET, etc.

    @Column(name = "retrieved_at", nullable = false)
    private Instant retrievedAt = Instant.now();

    @Column(name = "measurement_period", length = 64, nullable = false)
    private String measurementPeriod;

    @Column(name = "sample_size", nullable = false)
    private int sampleSize;

    @Column(name = "calculation_method", columnDefinition = "TEXT")
    private String calculationMethod;

    @Column(name = "comparison_baseline", columnDefinition = "TEXT")
    private String comparisonBaseline;

    @Column(name = "confidence_level", length = 24, nullable = false)
    private String confidenceLevel; // HIGH, MEDIUM, LOW, NONE

    @Column(length = 32, nullable = false)
    private String status; // VERIFIED, OBSERVED_PATTERN, HYPOTHESIS, INSUFFICIENT_DATA, UNAVAILABLE, CONFLICTING_DATA

    @Column(name = "is_demo", nullable = false)
    private boolean demo;

    @Column(columnDefinition = "TEXT")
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
