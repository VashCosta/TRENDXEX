package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * Stores SHA-256 hash of each opaque session token — never plaintext tokens.
 */
@Document(collection = "user_sessions")
public class UserSession {

    @Id
    private String tokenHash;

    @Indexed
    @Field("userId")
    private String userId;

    @Field("userAgent")
    private String userAgent;

    @Field("createdAt")
    private Instant createdAt = Instant.now();

    @Indexed(expireAfterSeconds = 0)
    @Field("expiresAt")
    private Instant expiresAt;

    private boolean revoked = false;

    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public boolean isRevoked() { return revoked; }
    public void setRevoked(boolean revoked) { this.revoked = revoked; }
}
