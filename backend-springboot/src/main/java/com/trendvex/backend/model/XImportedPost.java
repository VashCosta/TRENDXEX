package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "x_intel_posts")
public class XImportedPost {

    @Id
    private String postId;

    @Column(nullable = false)
    private String accountHandle;

    private String authorName;

    @Column(length = 2000, nullable = false)
    private String text;

    private String postUrl;
    private String publishedAt;
    private Long likes;
    private Long replies;
    private Long reposts;
    private Long quotes;
    private Long impressions;
    private Long followers;

    @Column(length = 1000)
    private String hashtagsJson;

    private String sentiment;
    private String category;
    private String provenance; // API_REPORTED, LOCALLY_CALCULATED, AI_CLASSIFIED, USER_IMPORTED
    private String sourceProvider;
    private boolean competitor;
    private Instant retrievedAt;

    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }
    public String getAccountHandle() { return accountHandle; }
    public void setAccountHandle(String accountHandle) { this.accountHandle = accountHandle; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getPostUrl() { return postUrl; }
    public void setPostUrl(String postUrl) { this.postUrl = postUrl; }
    public String getPublishedAt() { return publishedAt; }
    public void setPublishedAt(String publishedAt) { this.publishedAt = publishedAt; }
    public Long getLikes() { return likes; }
    public void setLikes(Long likes) { this.likes = likes; }
    public Long getReplies() { return replies; }
    public void setReplies(Long replies) { this.replies = replies; }
    public Long getReposts() { return reposts; }
    public void setReposts(Long reposts) { this.reposts = reposts; }
    public Long getQuotes() { return quotes; }
    public void setQuotes(Long quotes) { this.quotes = quotes; }
    public Long getImpressions() { return impressions; }
    public void setImpressions(Long impressions) { this.impressions = impressions; }
    public Long getFollowers() { return followers; }
    public void setFollowers(Long followers) { this.followers = followers; }
    public String getHashtagsJson() { return hashtagsJson; }
    public void setHashtagsJson(String hashtagsJson) { this.hashtagsJson = hashtagsJson; }
    public String getSentiment() { return sentiment; }
    public void setSentiment(String sentiment) { this.sentiment = sentiment; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getProvenance() { return provenance; }
    public void setProvenance(String provenance) { this.provenance = provenance; }
    public String getSourceProvider() { return sourceProvider; }
    public void setSourceProvider(String sourceProvider) { this.sourceProvider = sourceProvider; }
    public boolean isCompetitor() { return competitor; }
    public void setCompetitor(boolean competitor) { this.competitor = competitor; }
    public Instant getRetrievedAt() { return retrievedAt; }
    public void setRetrievedAt(Instant retrievedAt) { this.retrievedAt = retrievedAt; }
}
