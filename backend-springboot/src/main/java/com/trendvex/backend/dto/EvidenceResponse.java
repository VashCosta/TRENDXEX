package com.trendvex.backend.dto;

public class EvidenceResponse {
    private String id;
    private String evidenceId;
    private String platform;
    private String metric;
    private Object value;
    private String sourceApiField;
    private String source;
    private String retrievedAt;
    private String period;
    private int sampleSize;
    private String calculationMethod;
    private String comparisonBaseline;
    private String confidenceLevel;
    private String status;
    private boolean demo;
    private String notes;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getEvidenceId() { return evidenceId; }
    public void setEvidenceId(String evidenceId) { this.evidenceId = evidenceId; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getMetric() { return metric; }
    public void setMetric(String metric) { this.metric = metric; }

    public Object getValue() { return value; }
    public void setValue(Object value) { this.value = value; }

    public String getSourceApiField() { return sourceApiField; }
    public void setSourceApiField(String sourceApiField) { this.sourceApiField = sourceApiField; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getRetrievedAt() { return retrievedAt; }
    public void setRetrievedAt(String retrievedAt) { this.retrievedAt = retrievedAt; }

    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }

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
