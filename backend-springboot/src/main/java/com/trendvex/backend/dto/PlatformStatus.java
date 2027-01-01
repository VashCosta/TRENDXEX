package com.trendvex.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class PlatformStatus {

    private String platform;

    @JsonProperty("display_name")
    private String displayName;

    private boolean configured;

    @JsonProperty("supported_content_types")
    private List<String> supportedContentTypes;

    @JsonProperty("status_message")
    private String statusMessage;

    @JsonProperty("required_permissions")
    private String requiredPermissions;

    public PlatformStatus() {
    }

    public PlatformStatus(
            String platform,
            String displayName,
            boolean configured,
            List<String> supportedContentTypes,
            String statusMessage,
            String requiredPermissions
    ) {
        this.platform = platform;
        this.displayName = displayName;
        this.configured = configured;
        this.supportedContentTypes = supportedContentTypes;
        this.statusMessage = statusMessage;
        this.requiredPermissions = requiredPermissions;
    }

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

    public List<String> getSupportedContentTypes() {
        return supportedContentTypes;
    }

    public void setSupportedContentTypes(List<String> supportedContentTypes) {
        this.supportedContentTypes = supportedContentTypes;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
    }

    public String getRequiredPermissions() {
        return requiredPermissions;
    }

    public void setRequiredPermissions(String requiredPermissions) {
        this.requiredPermissions = requiredPermissions;
    }
}
