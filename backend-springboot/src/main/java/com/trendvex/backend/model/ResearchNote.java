package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;


import java.time.Instant;

@Document(collection = "research_notes")
public class ResearchNote {

    @Id
    private String id;
    private String category; // CONTENT_GAP, TREND_RELEVANCE, COMPETITOR_PATTERN, ANOMALY, CONTENT_PATTERN, AUDIENCE_CONVERSATION
    private String platform;
    private String title;
    private String summary;
    private String sourceUrl;
    private String publishedDate;
    private Instant retrievedAt = Instant.now();
    private boolean externalResearch;
    private String confidence; // HIGH, MEDIUM, LOW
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
