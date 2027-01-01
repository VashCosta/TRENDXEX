package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "x_manual_research")
public class ManualResearchImport {

    @Id
    private String id;

    private String sourceLabel; // e.g., GROK_MANUAL_IMPORT, USER_NOTE
    private String topic;

    @Column(length = 4000, nullable = false)
    private String summary;

    @Column(length = 2000)
    private String sourceUrlsJson;

    private String provenance; // USER_IMPORTED
    private Instant importedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSourceLabel() { return sourceLabel; }
    public void setSourceLabel(String sourceLabel) { this.sourceLabel = sourceLabel; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getSourceUrlsJson() { return sourceUrlsJson; }
    public void setSourceUrlsJson(String sourceUrlsJson) { this.sourceUrlsJson = sourceUrlsJson; }
    public String getProvenance() { return provenance; }
    public void setProvenance(String provenance) { this.provenance = provenance; }
    public Instant getImportedAt() { return importedAt; }
    public void setImportedAt(Instant importedAt) { this.importedAt = importedAt; }
}
