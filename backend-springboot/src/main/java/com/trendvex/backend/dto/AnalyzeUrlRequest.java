package com.trendvex.backend.dto;

import jakarta.validation.constraints.NotNull;

public class AnalyzeUrlRequest {

    @NotNull(message = "URL is required.")
    private String url;

    public AnalyzeUrlRequest() {
    }

    public AnalyzeUrlRequest(String url) {
        this.url = url;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
