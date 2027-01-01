package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.Locale;

/**
 * Stores salted SHA-256 hash of 6-digit single-use OTP codes with short expiration and attempt limits.
 * Persisted in 'auth_otps' (registration/login) or 'password_resets' (password recovery).
 */
@Document(collection = "auth_otps")
public class AuthOtpToken {

    @Id
    private String id;

    private String email;

    @Field("normalizedEmail")
    private String normalizedEmail;

    private String purpose; // SIGNUP_VERIFY, PASSWORD_RESET, LOGIN_OTP

    @Field("otpHash")
    private String otpHash;

    private String salt;

    private int attempts = 0;

    @Field("maxAttempts")
    private int maxAttempts = 5;

    @Field("requestIp")
    private String requestIp;

    @Field("createdAt")
    private Instant createdAt = Instant.now();

    @Indexed(expireAfterSeconds = 0)
    @Field("expiresAt")
    private Instant expiresAt;

    @Field("consumedAt")
    private Instant usedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getEmail() { return email != null ? email : normalizedEmail; }
    public void setEmail(String email) {
        this.email = email;
        this.normalizedEmail = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public String getNormalizedEmail() {
        if (normalizedEmail != null) return normalizedEmail;
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
    public void setNormalizedEmail(String normalizedEmail) { this.normalizedEmail = normalizedEmail; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public String getOtpHash() { return otpHash; }
    public void setOtpHash(String otpHash) { this.otpHash = otpHash; }

    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }

    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }

    public int getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }

    public String getRequestIp() { return requestIp; }
    public void setRequestIp(String requestIp) { this.requestIp = requestIp; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public Instant getUsedAt() { return usedAt; }
    public void setUsedAt(Instant usedAt) { this.usedAt = usedAt; }
}
