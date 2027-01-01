package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * Persistent transactional email outbox job.
 */
@Document(collection = "email_outbox")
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
    private String id;

    @Indexed(unique = true)
    @Field("idempotencyKey")
    private String idempotencyKey;

    @Field("jobType")
    private String jobType;

    @Field("relatedEntityType")
    private String relatedEntityType;

    @Field("relatedEntityId")
    private String relatedEntityId;

    @Field("recipientEmail")
    private String recipientEmail;

    @Field("replyToEmail")
    private String replyToEmail;

    @Field("subject")
    private String subject;

    @Field("htmlBody")
    private String htmlBody;

    @Field("textBody")
    private String textBody;

    @Field("status")
    private String status = STATUS_PENDING;

    @Field("attempts")
    private int attempts = 0;

    @Field("maxAttempts")
    private int maxAttempts = 5;

    @Field("nextAttemptAt")
    private Instant nextAttemptAt = Instant.now();

    @Indexed(sparse = true)
    @Field("providerMessageId")
    private String providerMessageId;

    @Field("lastErrorCode")
    private String lastErrorCode;

    @Field("lastErrorMessage")
    private String lastErrorMessage;

    @Field("lastHttpStatus")
    private int lastHttpStatus;

    @Field("apiAcceptedAt")
    private Instant apiAcceptedAt;

    @Field("deliveredAt")
    private Instant deliveredAt;

    @Field("bouncedAt")
    private Instant bouncedAt;

    @Field("lastAttemptAt")
    private Instant lastAttemptAt;

    @Field("createdAt")
    private Instant createdAt = Instant.now();

    @Field("updatedAt")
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
