package com.trendvex.backend.model.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * MongoDB document for collection 'pending_registrations'.
 * Stores temporary unverified registrations until OTP verification promotes them to 'users'.
 * Never stores plaintext passwords.
 */
@Document(collection = "pending_registrations")
public class PendingRegistrationDocument {

    @Id
    private String registrationId;

    @Field("fullName")
    private String fullName;

    @Indexed(unique = true)
    @Field("normalizedEmail")
    private String normalizedEmail;

    @Field("passwordHash")
    private String passwordHash;

    @Field("createdAt")
    private Instant createdAt;

    @Field("expiresAt")
    private Instant expiresAt;

    @Field("verificationStatus")
    private String verificationStatus = "PENDING_OTP"; // PENDING_OTP, DELIVERY_FAILED, PROMOTED, EXPIRED

    public String getRegistrationId() { return registrationId; }
    public void setRegistrationId(String registrationId) { this.registrationId = registrationId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getNormalizedEmail() { return normalizedEmail; }
    public void setNormalizedEmail(String normalizedEmail) { this.normalizedEmail = normalizedEmail; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }
}
