package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "contact_enquiries")
public class ContactEnquiry {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(length = 150, nullable = false)
    private String name;

    @Column(length = 200, nullable = false)
    private String email;

    @Column(length = 150)
    private String company;

    @Column(name = "service_interest", length = 150, nullable = false)
    private String serviceInterest;

    @Column(length = 200)
    private String subject;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String message;

    @Column(name = "receiver_email", length = 200)
    private String receiverEmail;

    @Column(name = "email_delivery_status", length = 40)
    private String emailDeliveryStatus = "PENDING"; // DELIVERED, FAILED_NOT_CONFIGURED, FAILED_PROVIDER_ERROR

    @Column(name = "email_delivery_detail", columnDefinition = "TEXT")
    private String emailDeliveryDetail;

    @Column(name = "email_provider_message_id", length = 120)
    private String emailProviderMessageId;

    @Column(name = "email_notification_pending")
    private Boolean emailNotificationPending = Boolean.FALSE;

    @Column(name = "email_retry_count")
    private Integer emailRetryCount = 0;

    @Column(name = "email_next_retry_at")
    private Instant emailNextRetryAt;

    @Column(name = "submitted_ip", length = 64)
    private String submittedIp;

    @Column(name = "created_at", nullable = false)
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
