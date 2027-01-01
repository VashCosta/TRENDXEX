package com.trendvex.backend.dto;

import java.util.List;

public class SocialAccountResponse {

    private String platform;
    private String displayName;
    private boolean configured;
    private String status;
    private String accountHandle;
    private List<String> supportedContentTypes;
    private String requiredPermissions;
    private String lastSyncedAt;
    private String message;

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean isConfigured() {
        return configured;
    }

    public void setConfigured(boolean configured) {
        this.configured = configured;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getAccountHandle() {
        return accountHandle;
    }

    public void setAccountHandle(String accountHandle) {
        this.accountHandle = accountHandle;
    }

    public List<String> getSupportedContentTypes() {
        return supportedContentTypes;
    }

    public void setSupportedContentTypes(List<String> supportedContentTypes) {
        this.supportedContentTypes = supportedContentTypes;
    }

    public String getRequiredPermissions() {
        return requiredPermissions;
    }

    public void setRequiredPermissions(String requiredPermissions) {
        this.requiredPermissions = requiredPermissions;
    }

    public String getLastSyncedAt() {
        return lastSyncedAt;
    }

    public void setLastSyncedAt(String lastSyncedAt) {
        this.lastSyncedAt = lastSyncedAt;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
