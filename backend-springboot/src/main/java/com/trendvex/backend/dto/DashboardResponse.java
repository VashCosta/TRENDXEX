package com.trendvex.backend.dto;

import java.util.List;
import java.util.Map;

public class DashboardResponse {

    private Long totalFollowers;
    private Long totalViews;
    private Long totalEngagements;
    private Double engagementRate;
    private int recordCount;
    private boolean hasDemoRecords;
    private String lastSyncedAt;
    private List<Map<String, Object>> platformBreakdown;
    private List<Map<String, Object>> topContent;
    private List<SocialAccountResponse> integrations;
    private Map<String, Object> primaryRecommendation;

    public Long getTotalFollowers() {
        return totalFollowers;
    }

    public void setTotalFollowers(Long totalFollowers) {
        this.totalFollowers = totalFollowers;
    }

    public Long getTotalViews() {
        return totalViews;
    }

    public void setTotalViews(Long totalViews) {
        this.totalViews = totalViews;
    }

    public Long getTotalEngagements() {
        return totalEngagements;
    }

    public void setTotalEngagements(Long totalEngagements) {
        this.totalEngagements = totalEngagements;
    }

    public Double getEngagementRate() {
        return engagementRate;
    }

    public void setEngagementRate(Double engagementRate) {
        this.engagementRate = engagementRate;
    }

    public int getRecordCount() {
        return recordCount;
    }

    public void setRecordCount(int recordCount) {
        this.recordCount = recordCount;
    }

    public boolean isHasDemoRecords() {
        return hasDemoRecords;
    }

    public void setHasDemoRecords(boolean hasDemoRecords) {
        this.hasDemoRecords = hasDemoRecords;
    }

    public String getLastSyncedAt() {
        return lastSyncedAt;
    }

    public void setLastSyncedAt(String lastSyncedAt) {
        this.lastSyncedAt = lastSyncedAt;
    }

    public List<Map<String, Object>> getPlatformBreakdown() {
        return platformBreakdown;
    }

    public void setPlatformBreakdown(List<Map<String, Object>> platformBreakdown) {
        this.platformBreakdown = platformBreakdown;
    }

    public List<Map<String, Object>> getTopContent() {
        return topContent;
    }

    public void setTopContent(List<Map<String, Object>> topContent) {
        this.topContent = topContent;
    }

    public List<SocialAccountResponse> getIntegrations() {
        return integrations;
    }

    public void setIntegrations(List<SocialAccountResponse> integrations) {
        this.integrations = integrations;
    }

    public Map<String, Object> getPrimaryRecommendation() {
        return primaryRecommendation;
    }

    public void setPrimaryRecommendation(Map<String, Object> primaryRecommendation) {
        this.primaryRecommendation = primaryRecommendation;
    }
}
