package com.trendvex.backend.model.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/** MongoDB document for collection 'enquiries' — website contact submissions. */
@Document(collection = "enquiries")
public class EnquiryDocument {

    @Id
    private String id;

    private String name;
    private String email;
    private String company;
    @Field("service_interest")
    private String serviceInterest;
    private String subject;
    private String message;
    @Field("submitted_ip")
    private String submittedIp;

    @Field("receiver_email")
    private String receiverEmail;

    @Field("email_delivery_status")
    private String emailDeliveryStatus;

    @Field("email_notification_pending")
    private boolean emailNotificationPending;

    @Field("email_retry_count")
    private int emailRetryCount;

    @Field("email_next_retry_at")
    private Instant emailNextRetryAt;

    @Field("email_provider_message_id")
    private String emailProviderMessageId;

    @Field("email_failure_detail")
    private String emailFailureDetail;

    @Field("created_at")
    private Instant createdAt;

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
    public String getSubmittedIp() { return submittedIp; }
    public void setSubmittedIp(String submittedIp) { this.submittedIp = submittedIp; }
    public String getReceiverEmail() { return receiverEmail; }
    public void setReceiverEmail(String receiverEmail) { this.receiverEmail = receiverEmail; }
    public String getEmailDeliveryStatus() { return emailDeliveryStatus; }
    public void setEmailDeliveryStatus(String emailDeliveryStatus) { this.emailDeliveryStatus = emailDeliveryStatus; }
    public boolean isEmailNotificationPending() { return emailNotificationPending; }
    public void setEmailNotificationPending(boolean emailNotificationPending) { this.emailNotificationPending = emailNotificationPending; }
    public int getEmailRetryCount() { return emailRetryCount; }
    public void setEmailRetryCount(int emailRetryCount) { this.emailRetryCount = emailRetryCount; }
    public Instant getEmailNextRetryAt() { return emailNextRetryAt; }
    public void setEmailNextRetryAt(Instant emailNextRetryAt) { this.emailNextRetryAt = emailNextRetryAt; }
    public String getEmailProviderMessageId() { return emailProviderMessageId; }
    public void setEmailProviderMessageId(String emailProviderMessageId) { this.emailProviderMessageId = emailProviderMessageId; }
    public String getEmailFailureDetail() { return emailFailureDetail; }
    public void setEmailFailureDetail(String emailFailureDetail) { this.emailFailureDetail = emailFailureDetail; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
