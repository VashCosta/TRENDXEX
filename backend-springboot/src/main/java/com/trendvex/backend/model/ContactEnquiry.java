package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Document(collection = "enquiries")
public class ContactEnquiry {

    @Id
    private String id;

    private String name;
    private String email;
    private String company;

    @Field("service_interest")
    private String serviceInterest;

    private String subject;
    private String message;

    @Field("receiver_email")
    private String receiverEmail;

    @Field("email_delivery_status")
    private String emailDeliveryStatus = "PENDING"; // DELIVERED, FAILED_NOT_CONFIGURED, FAILED_PROVIDER_ERROR

    @Field("email_delivery_detail")
    private String emailDeliveryDetail;

    @Field("email_provider_message_id")
    private String emailProviderMessageId;

    @Field("email_notification_pending")
    private Boolean emailNotificationPending = Boolean.FALSE;

    @Field("email_retry_count")
    private Integer emailRetryCount = 0;

    @Field("email_next_retry_at")
    private Instant emailNextRetryAt;

    @Field("submitted_ip")
    private String submittedIp;

    @Field("created_at")
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }

    public String getServiceInterest() { return serviceInterest; }
    public void setServiceInterest(String serviceInterest) { this.serviceInterest = serviceInterest; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getReceiverEmail() { return receiverEmail; }
    public void setReceiverEmail(String receiverEmail) { this.receiverEmail = receiverEmail; }

    public String getEmailDeliveryStatus() { return emailDeliveryStatus; }
    public void setEmailDeliveryStatus(String emailDeliveryStatus) { this.emailDeliveryStatus = emailDeliveryStatus; }

    public String getEmailDeliveryDetail() { return emailDeliveryDetail; }
    public void setEmailDeliveryDetail(String emailDeliveryDetail) { this.emailDeliveryDetail = emailDeliveryDetail; }

    public String getEmailProviderMessageId() { return emailProviderMessageId; }
    public void setEmailProviderMessageId(String emailProviderMessageId) { this.emailProviderMessageId = emailProviderMessageId; }

    public boolean isEmailNotificationPending() { return Boolean.TRUE.equals(emailNotificationPending); }
    public void setEmailNotificationPending(boolean emailNotificationPending) { this.emailNotificationPending = emailNotificationPending; }

    public int getEmailRetryCount() { return emailRetryCount != null ? emailRetryCount : 0; }
    public void setEmailRetryCount(int emailRetryCount) { this.emailRetryCount = emailRetryCount; }

    public Instant getEmailNextRetryAt() { return emailNextRetryAt; }
    public void setEmailNextRetryAt(Instant emailNextRetryAt) { this.emailNextRetryAt = emailNextRetryAt; }

    public String getSubmittedIp() { return submittedIp; }
    public void setSubmittedIp(String submittedIp) { this.submittedIp = submittedIp; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
