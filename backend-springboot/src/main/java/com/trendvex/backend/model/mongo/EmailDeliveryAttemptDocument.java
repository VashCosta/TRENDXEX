package com.trendvex.backend.model.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/** MongoDB mirror for 'email_delivery_attempts' — masked, secret-free delivery diagnostics. */
@Document(collection = "email_delivery_attempts")
public class EmailDeliveryAttemptDocument {

    @Id
    private String id;

    @Field("requestId")
    private String requestId;

    @Field("purpose")
    private String purpose;

    @Field("maskedRecipient")
    private String maskedRecipient;

    @Field("senderDomain")
    private String senderDomain;

    @Field("status")
    private String status;

    @Field("errorCode")
    private String errorCode;

    @Field("httpStatus")
    private int httpStatus;

    @Field("providerMessageId")
    private String providerMessageId;

    @Field("failureDetail")
    private String failureDetail;

    @Field("createdAt")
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
