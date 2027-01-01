package com.trendvex.backend.model.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.Map;

/** MongoDB document for collection 'analytics_snapshots' — periodic performance records. */
@Document(collection = "analytics_snapshots")
public class AnalyticsSnapshotDocument {

    @Id
    private String id;

    @Field("owner_user_id")
    private String ownerUserId;

    private String platform;

    @Field("account_handle")
    private String accountHandle;

    private String period;
    private Map<String, Object> metrics;
    private String source;

    @Field("captured_at")
    private Instant capturedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(String ownerUserId) { this.ownerUserId = ownerUserId; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
    public String getAccountHandle() { return accountHandle; }
    public void setAccountHandle(String accountHandle) { this.accountHandle = accountHandle; }
    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }
    public Map<String, Object> getMetrics() { return metrics; }
    public void setMetrics(Map<String, Object> metrics) { this.metrics = metrics; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public Instant getCapturedAt() { return capturedAt; }
    public void setCapturedAt(Instant capturedAt) { this.capturedAt = capturedAt; }
}
