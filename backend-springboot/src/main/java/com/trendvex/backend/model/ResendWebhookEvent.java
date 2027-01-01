package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Tracks processed Resend webhook event IDs (svix-id) for idempotent handling.
 */
@Entity
@Table(name = "resend_webhook_events", indexes = {
        @Index(name = "idx_rwe_msg_id", columnList = "providerMessageId")
})
public class ResendWebhookEvent {

    @Id
    @Column(length = 128, nullable = false)
    private String svixId;

    @Column(nullable = false, length = 80)
    private String eventType;

    @Column(length = 128)
    private String providerMessageId;

    @Column(length = 40)
    private String appliedStatus;

    @Column(nullable = false)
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
