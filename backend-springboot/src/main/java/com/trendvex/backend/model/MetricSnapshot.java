package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "metric_snapshots")
public class MetricSnapshot {

    @Id
    @Column(length = 40, nullable = false)
    private String id;

    @Column(name = "analysis_run_id", length = 40)
    private String analysisRunId;

    @Column(length = 32, nullable = false)
    private String platform;

    @Column(name = "account_id", length = 150)
    private String accountId;

    @Column(name = "content_id", length = 120)
    private String contentId;

    @Column(name = "views")
    private Long views;

    @Column(name = "likes")
    private Long likes;

    @Column(name = "comments")
    private Long comments;

    @Column(name = "shares_or_reposts")
    private Long sharesOrReposts;

    @Column(name = "subscribers_or_followers")
    private Long subscribersOrFollowers;

    @Column(name = "engagement_rate")
    private Double engagementRate;

    @Column(length = 80, nullable = false)
    private String source;

    @Column(name = "is_demo", nullable = false)
    private boolean demo;

    @Column(name = "captured_at", nullable = false)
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
