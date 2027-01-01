package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Audit trail for transactional email delivery attempts.
 * Never stores plaintext OTPs, passwords, API keys, or full unmasked user emails.
 */
@Entity
@Table(name = "email_delivery_attempts", indexes = {
        @Index(name = "idx_eda_request_id", columnList = "requestId"),
        @Index(name = "idx_eda_created_at", columnList = "createdAt")
})
public class EmailDeliveryAttempt {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 64)
    private String requestId;

    @Column(nullable = false, length = 40)
    private String purpose;

    @Column(nullable = false, length = 200)
    private String maskedRecipient;

    @Column(length = 160)
    private String senderDomain;

    @Column(nullable = false, length = 40)
    private String status; // DELIVERED, EMAIL_DOMAIN_NOT_VERIFIED, FAILED_NOT_CONFIGURED, FAILED_PROVIDER_ERROR

    @Column(length = 64)
    private String errorCode;

    private int httpStatus;

    @Column(length = 128)
    private String providerMessageId;

    @Column(length = 500)
    private String failureDetail;

    @Column(nullable = false)
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public String getMaskedRecipient() { return maskedRecipient; }
    public void setMaskedRecipient(String maskedRecipient) { this.maskedRecipient = maskedRecipient; }
    public String getSenderDomain() { return senderDomain; }
    public void setSenderDomain(String senderDomain) { this.senderDomain = senderDomain; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public int getHttpStatus() { return httpStatus; }
    public void setHttpStatus(int httpStatus) { this.httpStatus = httpStatus; }
    public String getProviderMessageId() { return providerMessageId; }
    public void setProviderMessageId(String providerMessageId) { this.providerMessageId = providerMessageId; }
    public String getFailureDetail() { return failureDetail; }
    public void setFailureDetail(String failureDetail) { this.failureDetail = failureDetail; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
