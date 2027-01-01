package com.trendvex.backend.model.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * MongoDB document for collection 'auth_otps'.
 * Stores salted SHA-256 hashes of single-use OTPs for REGISTRATION and LOGIN_OTP.
 * Password recovery OTPs live separately in 'password_resets'.
 */
@Document(collection = "auth_otps")
public class AuthOtpDocument {

    @Id
    private String id;

    @Field("normalizedEmail")
    private String normalizedEmail;

    @Field("otpHash")
    private String otpHash;

    @Field("salt")
    private String salt;

    @Field("purpose")
    private String purpose; // REGISTRATION, LOGIN_OTP

    @Field("registrationId")
    private String registrationId;

    @Field("requestIp")
    private String requestIp;

    @Field("createdAt")
    private Instant createdAt;

    @Field("expiresAt")
    private Instant expiresAt;

    @Field("attempts")
    private int attempts;

    @Field("maxAttempts")
    private int maxAttempts = 5;

    @Field("consumedAt")
    private Instant consumedAt;

    @Field("deliveryStatus")
    private String deliveryStatus; // PENDING, DELIVERED, FAILED_NOT_CONFIGURED, FAILED_PROVIDER_ERROR

    @Field("providerMessageId")
    private String providerMessageId;

    @Field("failureReason")
    private String failureReason;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNormalizedEmail() { return normalizedEmail; }
    public void setNormalizedEmail(String normalizedEmail) { this.normalizedEmail = normalizedEmail; }
    public String getOtpHash() { return otpHash; }
    public void setOtpHash(String otpHash) { this.otpHash = otpHash; }
    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public String getRegistrationId() { return registrationId; }
    public void setRegistrationId(String registrationId) { this.registrationId = registrationId; }
    public String getRequestIp() { return requestIp; }
    public void setRequestIp(String requestIp) { this.requestIp = requestIp; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public int getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
    public Instant getConsumedAt() { return consumedAt; }
    public void setConsumedAt(Instant consumedAt) { this.consumedAt = consumedAt; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }
    public String getProviderMessageId() { return providerMessageId; }
    public void setProviderMessageId(String providerMessageId) { this.providerMessageId = providerMessageId; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
}
