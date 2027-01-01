package com.trendvex.backend.model.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.Map;

/**
 * Timestamped user activity audit trail stored in MongoDB collection 'user_activities'.
 * Never stores plaintext passwords, OTPs, session tokens, or API secrets.
 */
@Document(collection = "user_activities")
public class UserActivityDocument {

    @Id
    private String id;

    @Field("userId")
    private String userId;

    @Field("normalizedEmail")
    private String normalizedEmail;

    @Field("eventType")
    private String eventType;

    @Field("description")
    private String description;

    @Field("userAgent")
    private String userAgent;

    @Field("metadata")
    private Map<String, Object> metadata;

    @Field("occurredAt")
    private Instant occurredAt;

    @Field("createdAt")
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getNormalizedEmail() { return normalizedEmail; }
    public void setNormalizedEmail(String normalizedEmail) { this.normalizedEmail = normalizedEmail; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }

    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }

    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
