package com.trendvex.backend.service.email;

import com.trendvex.backend.service.TransactionalEmailService;

/**
 * Abstraction for server-side transactional email providers.
 * Active provider is selected via EMAIL_PROVIDER (APPS_SCRIPT default, RESEND optional).
 * Never marks a message as DELIVERED on send acceptance alone — providers return
 * RELAY_ACCEPTED (Apps Script) or API_ACCEPTED (Resend).
 */
public interface EmailProvider {

    record EmailMessage(
            String requestId,
            String purpose,
            String to,
            String subject,
            String textBody,
            String htmlBody,
            String replyTo,
            String idempotencyKey
    ) {}

    record EmailHealthStatus(
            String provider,
            boolean configured,
            boolean healthy,
            boolean ready,
            String status,
            String detail,
            Integer remainingDailyQuota
    ) {}

    String providerName();

    String acceptedStatus();

    boolean isConfigured();

    String senderIdentifier();

    TransactionalEmailService.EmailDeliveryResult send(EmailMessage message);

    EmailHealthStatus checkHealth(boolean forceRefresh);
}
