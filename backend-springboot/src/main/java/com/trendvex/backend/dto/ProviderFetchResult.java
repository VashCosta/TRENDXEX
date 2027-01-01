package com.trendvex.backend.dto;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProviderFetchResult {
    private boolean success;
    private String status;
    private String message;
    private String contentId;
    private String title;
    private String description;
    private String creator;
    private String authorUrl;
    private String channelId;
    private String publishedAt;
    private String thumbnailUrl;
    private String permalink;
    private Integer durationSeconds;
    private List<String> tags = Collections.emptyList();
    private Map<String, Object> metrics = new HashMap<>();
    private List<String> retrievedComments = Collections.emptyList();
    private Map<String, Object> rawData;

    public static ProviderFetchResult failure(String status, String message) {
        ProviderFetchResult res = new ProviderFetchResult();
        res.success = false;
        res.status = status;
        res.message = message;
        return res;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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

    public String getChannelId() {
        return channelId;
    }

    public void setChannelId(String channelId) {
        this.channelId = channelId;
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

    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Integer durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags != null ? tags : Collections.emptyList();
    }

    public Map<String, Object> getMetrics() {
        return metrics;
    }

    public void setMetrics(Map<String, Object> metrics) {
        this.metrics = metrics != null ? metrics : new HashMap<>();
    }

    public List<String> getRetrievedComments() {
        return retrievedComments;
    }

    public void setRetrievedComments(List<String> retrievedComments) {
        this.retrievedComments = retrievedComments != null ? retrievedComments : Collections.emptyList();
    }

    public Map<String, Object> getRawData() {
        return rawData;
    }

    public void setRawData(Map<String, Object> rawData) {
        this.rawData = rawData;
    }
}
