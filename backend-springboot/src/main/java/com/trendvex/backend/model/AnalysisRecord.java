package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "analyses")
public class AnalysisRecord {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "owner_user_id", length = 36)
    private String ownerUserId;

    @Column(name = "submitted_url", columnDefinition = "TEXT", nullable = false)
    private String submittedUrl;

    @Column(name = "normalized_url", columnDefinition = "TEXT", nullable = false)
    private String normalizedUrl;

    @Column(length = 50, nullable = false)
    private String platform;

    @Column(name = "content_type", length = 50, nullable = false)
    private String contentType;

    @Column(name = "content_id", length = 100)
    private String contentId;

    @Column(columnDefinition = "TEXT")
    private String title;

    @Column(length = 200)
    private String creator;

    @Column(name = "author_url", columnDefinition = "TEXT")
    private String authorUrl;

    @Column(name = "published_at", length = 100)
    private String publishedAt;

    @Column(name = "thumbnail_url", columnDefinition = "TEXT")
    private String thumbnailUrl;

    @Column(columnDefinition = "TEXT")
    private String permalink;

    @Column(name = "retrieval_status", length = 50, nullable = false)
    private String retrievalStatus = "live_success";

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;

    @Column(name = "metrics_json", columnDefinition = "TEXT")
    private String metricsJson;

    @Column(name = "sentiment_json", columnDefinition = "TEXT")
    private String sentimentJson;

    @Column(name = "content_intelligence_json", columnDefinition = "TEXT")
    private String contentIntelligenceJson;

    @Column(name = "recommendations_json", columnDefinition = "TEXT")
    private String recommendationsJson;

    @Column(name = "transparency_json", columnDefinition = "TEXT")
    private String transparencyJson;

    @Column(name = "raw_data_json", columnDefinition = "TEXT")
    private String rawDataJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getOwnerUserId() {
        return ownerUserId;
    }

    public void setOwnerUserId(String ownerUserId) {
        this.ownerUserId = ownerUserId;
    }

    public String getSubmittedUrl() {
        return submittedUrl;
    }

    public void setSubmittedUrl(String submittedUrl) {
        this.submittedUrl = submittedUrl;
    }

    public String getNormalizedUrl() {
        return normalizedUrl;
    }

    public void setNormalizedUrl(String normalizedUrl) {
        this.normalizedUrl = normalizedUrl;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getContentId() {
        return contentId;
    }

    public void setContentId(String contentId) {
        this.contentId = contentId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCreator() {
        return creator;
    }

    public void setCreator(String creator) {
        this.creator = creator;
    }

    public String getAuthorUrl() {
        return authorUrl;
    }

    public void setAuthorUrl(String authorUrl) {
        this.authorUrl = authorUrl;
    }

    public String getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(String publishedAt) {
        this.publishedAt = publishedAt;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    public void setThumbnailUrl(String thumbnailUrl) {
        this.thumbnailUrl = thumbnailUrl;
    }

    public String getPermalink() {
        return permalink;
    }

    public void setPermalink(String permalink) {
        this.permalink = permalink;
    }

    public String getRetrievalStatus() {
        return retrievalStatus;
    }

    public void setRetrievalStatus(String retrievalStatus) {
        this.retrievalStatus = retrievalStatus;
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean demo) {
        this.demo = demo;
    }

    public String getMetricsJson() {
        return metricsJson;
    }

    public void setMetricsJson(String metricsJson) {
        this.metricsJson = metricsJson;
    }

    public String getSentimentJson() {
        return sentimentJson;
    }

    public void setSentimentJson(String sentimentJson) {
        this.sentimentJson = sentimentJson;
    }

    public String getContentIntelligenceJson() {
        return contentIntelligenceJson;
    }

    public void setContentIntelligenceJson(String contentIntelligenceJson) {
        this.contentIntelligenceJson = contentIntelligenceJson;
    }

    public String getRecommendationsJson() {
        return recommendationsJson;
    }

    public void setRecommendationsJson(String recommendationsJson) {
        this.recommendationsJson = recommendationsJson;
    }

    public String getTransparencyJson() {
        return transparencyJson;
    }

    public void setTransparencyJson(String transparencyJson) {
        this.transparencyJson = transparencyJson;
    }

    public String getRawDataJson() {
        return rawDataJson;
    }

    public void setRawDataJson(String rawDataJson) {
        this.rawDataJson = rawDataJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
