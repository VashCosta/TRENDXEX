package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Persistent transactional email outbox job.
 * Status machine:
 *   PENDING -> PROCESSING -> RELAY_ACCEPTED | API_ACCEPTED -> DELIVERED | BOUNCED
 *   PENDING -> PROCESSING -> FAILED -> (retry with backoff) -> DEAD_LETTER
 * RELAY_ACCEPTED and API_ACCEPTED are NEVER treated as DELIVERED.
 */
@Entity
@Table(name = "email_outbox", indexes = {
        @Index(name = "idx_outbox_idempotency", columnList = "idempotencyKey", unique = true),
        @Index(name = "idx_outbox_poll", columnList = "status, nextAttemptAt"),
        @Index(name = "idx_outbox_msg_id", columnList = "providerMessageId"),
        @Index(name = "idx_outbox_related", columnList = "relatedEntityType, relatedEntityId")
})
public class EmailOutboxItem {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_PROCESSING = "PROCESSING";
    public static final String STATUS_RELAY_ACCEPTED = "RELAY_ACCEPTED";
    public static final String STATUS_API_ACCEPTED = "API_ACCEPTED";
    public static final String STATUS_DELIVERED = "DELIVERED";
    public static final String STATUS_BOUNCED = "BOUNCED";
    public static final String STATUS_FAILED = "FAILED";
    public static final String STATUS_DEAD_LETTER = "DEAD_LETTER";

    @Id
    @Column(length = 64, nullable = false)
    private String id;

    @Column(nullable = false, unique = true, length = 160)
    private String idempotencyKey;

    @Column(nullable = false, length = 40)
    private String jobType; // ENQUIRY_NOTIFICATION, ENQUIRY_ACK, PASSWORD_CHANGED

    @Column(length = 40)
    private String relatedEntityType; // ENQUIRY, USER

    @Column(length = 64)
    private String relatedEntityId;

    @Column(nullable = false, length = 200)
    private String recipientEmail;

    @Column(length = 200)
    private String replyToEmail;

    @Column(nullable = false, length = 300)
    private String subject;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String htmlBody;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String textBody;

    @Column(nullable = false, length = 32)
    private String status = STATUS_PENDING;

    @Column(nullable = false)
    private int attempts = 0;

    @Column(nullable = false)
    private int maxAttempts = 5;

    private Instant nextAttemptAt = Instant.now();

    @Column(length = 128)
    private String providerMessageId;

    @Column(length = 64)
    private String lastErrorCode;

    @Column(length = 600)
    private String lastErrorMessage;

    private int lastHttpStatus;

    private Instant apiAcceptedAt;
    private Instant deliveredAt;
    private Instant bouncedAt;
    private Instant lastAttemptAt;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public String getJobType() { return jobType; }
    public void setJobType(String jobType) { this.jobType = jobType; }
    public String getRelatedEntityType() { return relatedEntityType; }
    public void setRelatedEntityType(String relatedEntityType) { this.relatedEntityType = relatedEntityType; }
    public String getRelatedEntityId() { return relatedEntityId; }
    public void setRelatedEntityId(String relatedEntityId) { this.relatedEntityId = relatedEntityId; }
    public String getRecipientEmail() { return recipientEmail; }
    public void setRecipientEmail(String recipientEmail) { this.recipientEmail = recipientEmail; }
    public String getReplyToEmail() { return replyToEmail; }
    public void setReplyToEmail(String replyToEmail) { this.replyToEmail = replyToEmail; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getHtmlBody() { return htmlBody; }
    public void setHtmlBody(String htmlBody) { this.htmlBody = htmlBody; }
    public String getTextBody() { return textBody; }
    public void setTextBody(String textBody) { this.textBody = textBody; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public int getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public void setNextAttemptAt(Instant nextAttemptAt) { this.nextAttemptAt = nextAttemptAt; }
    public String getProviderMessageId() { return providerMessageId; }
    public void setProviderMessageId(String providerMessageId) { this.providerMessageId = providerMessageId; }
    public String getLastErrorCode() { return lastErrorCode; }
    public void setLastErrorCode(String lastErrorCode) { this.lastErrorCode = lastErrorCode; }
    public String getLastErrorMessage() { return lastErrorMessage; }
    public void setLastErrorMessage(String lastErrorMessage) { this.lastErrorMessage = lastErrorMessage; }
    public int getLastHttpStatus() { return lastHttpStatus; }
    public void setLastHttpStatus(int lastHttpStatus) { this.lastHttpStatus = lastHttpStatus; }
    public Instant getApiAcceptedAt() { return apiAcceptedAt; }
    public void setApiAcceptedAt(Instant apiAcceptedAt) { this.apiAcceptedAt = apiAcceptedAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(Instant deliveredAt) { this.deliveredAt = deliveredAt; }
    public Instant getBouncedAt() { return bouncedAt; }
    public void setBouncedAt(Instant bouncedAt) { this.bouncedAt = bouncedAt; }
    public Instant getLastAttemptAt() { return lastAttemptAt; }
    public void setLastAttemptAt(Instant lastAttemptAt) { this.lastAttemptAt = lastAttemptAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
