package com.trendvex.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class UrlDetectionResult {

    @JsonProperty("is_valid")
    private boolean valid;

    private String platform;

    @JsonProperty("content_type")
    private String contentType;

    @JsonProperty("content_id")
    private String contentId;

    @JsonProperty("normalized_url")
    private String normalizedUrl;

    private String error;

    public UrlDetectionResult() {
    }

    public static UrlDetectionResult invalid(String error) {
        UrlDetectionResult r = new UrlDetectionResult();
        r.valid = false;
        r.error = error;
        return r;
    }

    public static UrlDetectionResult valid(String platform, String contentType, String contentId, String normalizedUrl) {
        UrlDetectionResult r = new UrlDetectionResult();
        r.valid = true;
        r.platform = platform;
        r.contentType = contentType;
        r.contentId = contentId;
        r.normalizedUrl = normalizedUrl;
        return r;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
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

    public String getNormalizedUrl() {
        return normalizedUrl;
    }

    public void setNormalizedUrl(String normalizedUrl) {
        this.normalizedUrl = normalizedUrl;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
