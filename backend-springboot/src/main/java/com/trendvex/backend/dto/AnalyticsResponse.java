package com.trendvex.backend.dto;

import java.util.List;
import java.util.Map;

public class AnalyticsResponse {

    private String platform;
    private boolean configured;
    private String authMode;
    private String dataAvailabilityNote;
    private int recordCount;
    private boolean hasDemoRecords;
    private Long totalFollowers;
    private Long totalViews;
    private Long totalEngagements;
    private Double avgEngagementRate;
    private String lastSyncedAt;
    private List<Map<String, Object>> records;

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public boolean isConfigured() {
        return configured;
    }

    public void setConfigured(boolean configured) {
        this.configured = configured;
    }

    public String getAuthMode() {
        return authMode;
    }

    public void setAuthMode(String authMode) {
        this.authMode = authMode;
    }

    public String getDataAvailabilityNote() {
        return dataAvailabilityNote;
    }

    public void setDataAvailabilityNote(String dataAvailabilityNote) {
        this.dataAvailabilityNote = dataAvailabilityNote;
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

    public Double getAvgEngagementRate() {
        return avgEngagementRate;
    }

    public void setAvgEngagementRate(Double avgEngagementRate) {
        this.avgEngagementRate = avgEngagementRate;
    }

    public String getLastSyncedAt() {
        return lastSyncedAt;
    }

    public void setLastSyncedAt(String lastSyncedAt) {
        this.lastSyncedAt = lastSyncedAt;
    }

    public List<Map<String, Object>> getRecords() {
        return records;
    }

    public void setRecords(List<Map<String, Object>> records) {
        this.records = records;
    }
}
