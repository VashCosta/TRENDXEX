package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.Locale;

@Document(collection = "users")
public class AppUser {

    @Id
    private String id;

    @Field("fullName")
    private String fullName;

    private String email;

    @Indexed(unique = true)
    @Field("normalizedEmail")
    private String normalizedEmail;

    @Field("passwordHash")
    private String passwordHash;

    @Field("avatarUrl")
    private String avatarUrl;

    @Field("authProvider")
    private String authProvider = "EMAIL"; // EMAIL, GOOGLE, BOTH

    @Indexed(sparse = true)
    @Field("googleSub")
    private String googleSub;

    @Field("emailVerified")
    private boolean emailVerified = false;

    @Field("role")
    private String role = "USER"; // USER, ADMIN

    @Field("accountStatus")
    private String accountStatus = "ACTIVE";

    @Field("termsAcceptedAt")
    private Instant termsAcceptedAt;

    @Field("deletionRequestedAt")
    private Instant deletionRequestedAt;

    @Field("createdAt")
    private Instant createdAt = Instant.now();

    @Field("updatedAt")
    private Instant updatedAt = Instant.now();

    @Field("lastLoginAt")
    private Instant lastLoginAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) {
        this.email = email;
        this.normalizedEmail = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public String getNormalizedEmail() {
        if (normalizedEmail != null) return normalizedEmail;
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
    public void setNormalizedEmail(String normalizedEmail) { this.normalizedEmail = normalizedEmail; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getAuthProvider() { return authProvider; }
    public void setAuthProvider(String authProvider) { this.authProvider = authProvider; }

    public String getGoogleSub() { return googleSub; }
    public void setGoogleSub(String googleSub) { this.googleSub = googleSub; }

    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }

    public String getRole() { return role == null || role.isBlank() ? "USER" : role; }
    public void setRole(String role) { this.role = role; }

    public String getAccountStatus() {
        if (accountStatus != null && !accountStatus.isBlank()) return accountStatus;
        if (deletionRequestedAt != null) return "PENDING_DELETION";
        return emailVerified ? "ACTIVE" : "PENDING_VERIFICATION";
    }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }

    public Instant getTermsAcceptedAt() { return termsAcceptedAt; }
    public void setTermsAcceptedAt(Instant termsAcceptedAt) { this.termsAcceptedAt = termsAcceptedAt; }

    public Instant getDeletionRequestedAt() { return deletionRequestedAt; }
    public void setDeletionRequestedAt(Instant deletionRequestedAt) { this.deletionRequestedAt = deletionRequestedAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public Instant getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(Instant lastLoginAt) { this.lastLoginAt = lastLoginAt; }
}
