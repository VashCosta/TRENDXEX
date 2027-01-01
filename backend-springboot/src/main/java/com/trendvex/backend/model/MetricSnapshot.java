package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;


import java.time.Instant;

@Document(collection = "metric_snapshots")
public class MetricSnapshot {

    @Id
    private String id;
    private String analysisRunId;
    private String platform;
    private String accountId;
    private String contentId;
    private Long views;
    private Long likes;
    private Long comments;
    private Long sharesOrReposts;
    private Long subscribersOrFollowers;
    private Double engagementRate;
    private String source;
    private boolean demo;
    private Instant capturedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAnalysisRunId() { return analysisRunId; }
    public void setAnalysisRunId(String analysisRunId) { this.analysisRunId = analysisRunId; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }

    public String getContentId() { return contentId; }
    public void setContentId(String contentId) { this.contentId = contentId; }

    public Long getViews() { return views; }
    public void setViews(Long views) { this.views = views; }

    public Long getLikes() { return likes; }
    public void setLikes(Long likes) { this.likes = likes; }

    public Long getComments() { return comments; }
    public void setComments(Long comments) { this.comments = comments; }

    public Long getSharesOrReposts() { return sharesOrReposts; }
    public void setSharesOrReposts(Long sharesOrReposts) { this.sharesOrReposts = sharesOrReposts; }

    public Long getSubscribersOrFollowers() { return subscribersOrFollowers; }
    public void setSubscribersOrFollowers(Long subscribersOrFollowers) { this.subscribersOrFollowers = subscribersOrFollowers; }

    public Double getEngagementRate() { return engagementRate; }
    public void setEngagementRate(Double engagementRate) { this.engagementRate = engagementRate; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public boolean isDemo() { return demo; }
    public void setDemo(boolean demo) { this.demo = demo; }

    public Instant getCapturedAt() { return capturedAt; }
    public void setCapturedAt(Instant capturedAt) { this.capturedAt = capturedAt; }
}
