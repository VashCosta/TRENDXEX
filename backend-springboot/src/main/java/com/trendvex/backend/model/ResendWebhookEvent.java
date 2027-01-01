package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * Tracks processed Resend webhook event IDs (svix-id) for idempotent handling.
 */
@Document(collection = "resend_webhook_events")
public class ResendWebhookEvent {

    @Id
    private String svixId;

    @Field("eventType")
    private String eventType;

    @Indexed(sparse = true)
    @Field("providerMessageId")
    private String providerMessageId;

    @Field("appliedStatus")
    private String appliedStatus;

    @Field("receivedAt")
    private Instant receivedAt = Instant.now();

    public String getSvixId() { return svixId; }
    public void setSvixId(String svixId) { this.svixId = svixId; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getProviderMessageId() { return providerMessageId; }
    public void setProviderMessageId(String providerMessageId) { this.providerMessageId = providerMessageId; }
    public String getAppliedStatus() { return appliedStatus; }
    public void setAppliedStatus(String appliedStatus) { this.appliedStatus = appliedStatus; }
    public Instant getReceivedAt() { return receivedAt; }
    public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
}
