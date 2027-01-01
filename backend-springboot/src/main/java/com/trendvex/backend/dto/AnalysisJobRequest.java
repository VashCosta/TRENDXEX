package com.trendvex.backend.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AnalysisJobRequest {

    @JsonAlias({"socialUrl", "social_url", "url"})
    @NotBlank(message = "Please paste a YouTube or X link.")
    @Size(max = 2048, message = "URL exceeds maximum length.")
    private String socialUrl;

    public String getSocialUrl() { return socialUrl; }
    public void setSocialUrl(String socialUrl) { this.socialUrl = socialUrl; }
}
