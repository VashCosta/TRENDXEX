package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "research_notes")
public class ResearchNote {

    @Id
    @Column(length = 40, nullable = false)
    private String id;

    @Column(length = 64, nullable = false)
    private String category; // CONTENT_GAP, TREND_RELEVANCE, COMPETITOR_PATTERN, ANOMALY, CONTENT_PATTERN, AUDIENCE_CONVERSATION

    @Column(length = 32, nullable = false)
    private String platform;

    @Column(length = 220, nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String summary;

    @Column(name = "source_url", columnDefinition = "TEXT")
    private String sourceUrl;

    @Column(name = "published_date", length = 64)
    private String publishedDate;

    @Column(name = "retrieved_at", nullable = false)
    private Instant retrievedAt = Instant.now();

    @Column(name = "external_research", nullable = false)
    private boolean externalResearch;

    @Column(length = 32, nullable = false)
    private String confidence; // HIGH, MEDIUM, LOW

    @Column(columnDefinition = "TEXT")
    private String limitations;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public String getPublishedDate() { return publishedDate; }
    public void setPublishedDate(String publishedDate) { this.publishedDate = publishedDate; }

    public Instant getRetrievedAt() { return retrievedAt; }
    public void setRetrievedAt(Instant retrievedAt) { this.retrievedAt = retrievedAt; }

    public boolean isExternalResearch() { return externalResearch; }
    public void setExternalResearch(boolean externalResearch) { this.externalResearch = externalResearch; }

    public String getConfidence() { return confidence; }
    public void setConfidence(String confidence) { this.confidence = confidence; }

    public String getLimitations() { return limitations; }
    public void setLimitations(String limitations) { this.limitations = limitations; }
}
