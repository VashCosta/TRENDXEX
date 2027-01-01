package com.trendvex.backend.service;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.provider.HttpJsonHelper;
import com.trendvex.backend.service.email.EmailProvider;
import com.trendvex.backend.service.email.GoogleAppsScriptEmailProvider;
import com.trendvex.backend.service.email.ResendEmailProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Unified server-side transactional email orchestrator delegating to the active EmailProvider:
 * - APPS_SCRIPT (default): Google Apps Script Web App -> MailApp (returns RELAY_ACCEPTED).
 * - RESEND (optional): Resend HTTPS API (returns API_ACCEPTED).
 *
 * Guarantees:
 * - Never simulates delivery or fabricates OTPs.
 * - Never marks RELAY_ACCEPTED or API_ACCEPTED as DELIVERED.
 * - Enforces strict recipient separation (OTP -> requesting user only; Enquiry -> ENQUIRY_RECEIVER_EMAIL).
 * - Logs safe diagnostics only (never logs OTPs, passwords, relay secrets, API keys, or DB URIs).
 */
@Service
public class TransactionalEmailService {

    private static final Logger log = LoggerFactory.getLogger(TransactionalEmailService.class);

    public record EmailDeliveryResult(
            boolean delivered,
            String status, // RELAY_ACCEPTED, API_ACCEPTED, PENDING_EMAIL_CONFIG, FAILED_NOT_CONFIGURED, EMAIL_DOMAIN_NOT_VERIFIED, FAILED_PROVIDER_ERROR
            String detail,
            String messageId,
            int httpStatus,
            String failureCategory,
            String providerErrorName,
            String providerErrorMessage
    ) {}

    public record ProviderDomainStatus(
            boolean apiKeyConfigured,
            boolean apiKeyValid,
            boolean senderConfigured,
            String senderDomain,
            boolean senderDomainVerified,
            int registeredDomainCount,
            String status,
            String detail
    ) {}

    public static final String CODE_EMAIL_DOMAIN_NOT_VERIFIED = "EMAIL_DOMAIN_NOT_VERIFIED";
    public static final String CODE_PENDING_EMAIL_CONFIG = "PENDING_EMAIL_CONFIG";
    public static final String CODE_EMAIL_DELIVERY_DISABLED = "EMAIL_DELIVERY_DISABLED";
    public static final String STATUS_RELAY_ACCEPTED = GoogleAppsScriptEmailProvider.STATUS_RELAY_ACCEPTED;
    public static final String STATUS_API_ACCEPTED = ResendEmailProvider.STATUS_API_ACCEPTED;

    private final TrendvexProperties properties;
    private final GoogleAppsScriptEmailProvider appsScriptProvider;
    private final ResendEmailProvider resendProvider;
    private final com.trendvex.backend.repository.EmailDeliveryAttemptRepository attemptRepo;
    private final MongoAuthStoreService mongoAuthStore;

    public TransactionalEmailService(TrendvexProperties properties, HttpJsonHelper http) {
        this(properties, http, null, null);
    }

    public TransactionalEmailService(
            TrendvexProperties properties,
            HttpJsonHelper http,
            com.trendvex.backend.repository.EmailDeliveryAttemptRepository attemptRepo,
            MongoAuthStoreService mongoAuthStore
    ) {
        this(
                properties,
                new GoogleAppsScriptEmailProvider(properties, http),
                new ResendEmailProvider(properties, http),
                attemptRepo,
                mongoAuthStore
        );
    }

    @Autowired
    public TransactionalEmailService(
            TrendvexProperties properties,
            GoogleAppsScriptEmailProvider appsScriptProvider,
            ResendEmailProvider resendProvider,
            com.trendvex.backend.repository.EmailDeliveryAttemptRepository attemptRepo,
            MongoAuthStoreService mongoAuthStore
    ) {
        this.properties = properties;
        this.appsScriptProvider = appsScriptProvider;
        this.resendProvider = resendProvider;
        this.attemptRepo = attemptRepo;
        this.mongoAuthStore = mongoAuthStore;
    }

    public EmailProvider activeProvider() {
        String selected = properties.getEmailProvider();
        if (ResendEmailProvider.PROVIDER_NAME.equalsIgnoreCase(selected)) {
            return resendProvider;
        }
        return appsScriptProvider;
    }

    public String getActiveProviderName() {
        return activeProvider().providerName();
    }

    public boolean isEmailDeliveryEnabled() {
        return properties.isEmailDeliveryEnabled();
    }

    public boolean isConfigured() {
        return activeProvider().isConfigured();
    }

    public String extractSenderDomain() {
        return activeProvider().senderIdentifier();
    }

    public EmailProvider.EmailHealthStatus checkHealth() {
        return checkHealth(false);
    }

    public EmailProvider.EmailHealthStatus checkHealth(boolean forceRefresh) {
        return activeProvider().checkHealth(forceRefresh);
    }

    /** Backwards-compatible health status adapter for existing /api/auth/email-health contract. */
    public ProviderDomainStatus checkProviderDomainStatus() {
        return checkProviderDomainStatus(false);
    }

    public ProviderDomainStatus checkProviderDomainStatus(boolean forceRefresh) {
        EmailProvider provider = activeProvider();
        if (provider instanceof ResendEmailProvider resend) {
            return resend.checkDomainStatus(forceRefresh);
        }
        EmailProvider.EmailHealthStatus hs = provider.checkHealth(forceRefresh);
        String detail = hs.detail();
        if (hs.remainingDailyQuota() != null) {
            detail = detail + " (remaining daily quota: " + hs.remainingDailyQuota() + ")";
        }
        return new ProviderDomainStatus(
                hs.configured(),
                hs.healthy(),
                hs.configured(),
                provider.senderIdentifier(),
                hs.ready(),
                hs.ready() ? 1 : 0,
                hs.status(),
                detail
        );
    }

    public EmailDeliveryResult sendOtpEmail(String toEmail, String fullName, String otpCode, String purpose, int expiryMinutes) {
        return sendOtpEmail(UUID.randomUUID().toString(), toEmail, fullName, otpCode, purpose, expiryMinutes);
    }

    public EmailDeliveryResult sendOtpEmail(
            String requestId,
            String toEmail,
            String fullName,
            String otpCode,
            String purpose,
            int expiryMinutes
    ) {
        String recipient = toEmail == null ? "" : toEmail.trim().toLowerCase(Locale.ROOT);
        if (recipient.isEmpty() || !recipient.contains("@")) {
            return new EmailDeliveryResult(false, "FAILED_PROVIDER_ERROR",
                    "Invalid recipient email address.", null, 0, "INVALID_RECIPIENT", "invalid_recipient",
                    "Recipient email is missing or malformed.");
        }

        String title = switch (purpose) {
            case "PASSWORD_RESET" -> "Reset your TRENDVEX password";
            case "LOGIN_OTP" -> "Your TRENDVEX sign-in code";
            default -> "Verify your TRENDVEX account";
        };
        String actionText = switch (purpose) {
            case "PASSWORD_RESET" -> "Use the single-use verification code below to reset your TRENDVEX password.";
            case "LOGIN_OTP" -> "Use the single-use code below to sign in to your TRENDVEX account.";
            default -> "Enter the single-use verification code below to confirm your email and activate your TRENDVEX account.";
        };
        String safeName = HtmlUtils.htmlEscape(fullName == null || fullName.isBlank() ? "there" : fullName);
        String html = wrapBrandHtml(
                title,
                "<p style=\"margin:0 0 12px;color:#cbd5e1;font-size:14px;\">Hi " + safeName + ",</p>"
                        + "<p style=\"margin:0 0 20px;color:#cbd5e1;font-size:14px;line-height:1.5;\">" + actionText + "</p>"
                        + "<div style=\"background:#0f172a;border:1px solid #334155;border-radius:12px;padding:20px;text-align:center;margin:0 0 20px;\">"
                        + "<span style=\"font-family:monospace;font-size:34px;font-weight:700;letter-spacing:9px;color:#22d3ee;\">"
                        + HtmlUtils.htmlEscape(otpCode) + "</span></div>"
                        + "<p style=\"margin:0 0 10px;color:#e2e8f0;font-size:12px;font-weight:600;\">This code expires in " + expiryMinutes + " minutes and can only be used once.</p>"
                        + "<p style=\"margin:0;color:#94a3b8;font-size:12px;line-height:1.5;\"><strong>Security warning:</strong> Never share this code with anyone. TRENDVEX will never ask you for this code by phone, DM, or email. If you did not request this, you can safely ignore this message.</p>"
        );
        String text = "Hi " + (fullName == null ? "there" : fullName) + ",\n\n" + actionText
                + "\n\nVerification code: " + otpCode + "\nExpires in " + expiryMinutes
                + " minutes (single-use).\n\nSecurity warning: Never share this code with anyone.\n\n— TRENDVEX Security";

        // Strictly send ONLY to the requesting user's normalized email (never ENQUIRY_RECEIVER_EMAIL)
        return sendRaw(requestId, purpose, recipient, title, html, text, null, purpose + "-" + requestId);
    }

    public EmailDeliveryResult sendPasswordChangedEmail(String toEmail, String fullName) {
        String recipient = toEmail == null ? "" : toEmail.trim().toLowerCase(Locale.ROOT);
        String title = "Your TRENDVEX Password Was Changed";
        String safeName = HtmlUtils.htmlEscape(fullName == null || fullName.isBlank() ? "there" : fullName);
        String when = Instant.now().toString();
        String html = wrapBrandHtml(
                title,
                "<p style=\"margin:0 0 12px;color:#cbd5e1;font-size:14px;\">Hi " + safeName + ",</p>"
                        + "<p style=\"margin:0 0 12px;color:#cbd5e1;font-size:14px;\">Your TRENDVEX account password was successfully updated on "
                        + HtmlUtils.htmlEscape(when) + ".</p>"
                        + "<p style=\"margin:0;color:#94a3b8;font-size:12px;\">All previous active sessions have been signed out for your security. "
                        + "If this wasn't you, reset your password immediately.</p>"
        );
        String text = "Hi " + (fullName == null ? "there" : fullName)
                + ",\n\nYour TRENDVEX password was updated on " + when
                + ". All previous active sessions were signed out.\n\n— TRENDVEX Security";
        String reqId = UUID.randomUUID().toString();
        return sendRaw(reqId, "PASSWORD_CHANGED", recipient, title, html, text, null, "pwd-changed-" + reqId);
    }

    public record RenderedEmail(String toEmail, String replyTo, String subject, String html, String text) {}

    public RenderedEmail buildEnquiryNotificationEmail(
            String enquiryId,
            String submitterName,
            String submitterEmail,
            String company,
            String subject,
            String message,
            Instant submittedAt
    ) {
        String receiver = properties.getEnquiryReceiverEmail();
        String emailSubject = "New TRENDVEX Website Enquiry \u2013 " + subject;
        String safeName = HtmlUtils.htmlEscape(submitterName);
        String safeEmail = HtmlUtils.htmlEscape(submitterEmail);
        String safeCompany = HtmlUtils.htmlEscape(company == null || company.isBlank() ? "Not specified" : company);
        String safeSubject = HtmlUtils.htmlEscape(subject);
        String safeMessage = HtmlUtils.htmlEscape(message).replace("\n", "<br/>");
        String safeWhen = HtmlUtils.htmlEscape(submittedAt.toString());

        String html = wrapBrandHtml(
                "New Website Enquiry",
                "<table style=\"width:100%;border-collapse:collapse;font-size:13px;color:#e2e8f0;margin-bottom:16px;\">"
                        + row("Enquiry ID", HtmlUtils.htmlEscape(enquiryId))
                        + row("Full Name", safeName)
                        + row("Email", safeEmail)
                        + row("Company / Brand", safeCompany)
                        + row("Subject", safeSubject)
                        + row("Submitted At", safeWhen)
                        + "</table>"
                        + "<div style=\"background:#0f172a;border:1px solid #334155;border-radius:10px;padding:14px;color:#f1f5f9;font-size:13px;line-height:1.6;\">"
                        + safeMessage + "</div>"
                        + "<p style=\"margin:14px 0 0;color:#94a3b8;font-size:11px;\">Reply directly to this email to respond to "
                        + safeEmail + ".</p>"
        );
        String text = "New TRENDVEX Website Enquiry\n"
                + "Enquiry ID: " + enquiryId + "\n"
                + "Full Name: " + submitterName + "\n"
                + "Email: " + submitterEmail + "\n"
                + "Company / Brand: " + (company == null || company.isBlank() ? "Not specified" : company) + "\n"
                + "Subject: " + subject + "\n"
                + "Submitted At: " + submittedAt + "\n\n"
                + "Message:\n" + message + "\n";

        return new RenderedEmail(receiver, submitterEmail, emailSubject, html, text);
    }

    public RenderedEmail buildEnquiryAcknowledgementEmail(
            String enquiryId,
            String submitterName,
            String submitterEmail,
            String subject
    ) {
        String recipient = submitterEmail == null ? "" : submitterEmail.trim().toLowerCase(Locale.ROOT);
        String emailSubject = "We received your TRENDVEX enquiry \u2013 " + subject;
        String safeName = HtmlUtils.htmlEscape(submitterName == null || submitterName.isBlank() ? "there" : submitterName);
        String safeSubject = HtmlUtils.htmlEscape(subject);
        String html = wrapBrandHtml(
                "Enquiry Received",
                "<p style=\"margin:0 0 12px;color:#cbd5e1;font-size:14px;\">Hi " + safeName + ",</p>"
                        + "<p style=\"margin:0 0 14px;color:#cbd5e1;font-size:14px;line-height:1.5;\">"
                        + "Thank you for contacting TRENDVEX. We have received your enquiry regarding "
                        + "<strong style=\"color:#f8fafc;\">" + safeSubject + "</strong> and our team will follow up shortly.</p>"
                        + "<p style=\"margin:0;color:#94a3b8;font-size:12px;\">Reference ID: "
                        + HtmlUtils.htmlEscape(enquiryId) + "</p>"
        );
        String text = "Hi " + (submitterName == null || submitterName.isBlank() ? "there" : submitterName)
                + ",\n\nThank you for contacting TRENDVEX. We have received your enquiry regarding \""
                + subject + "\" and our team will follow up shortly.\n\nReference ID: " + enquiryId
                + "\n\n— TRENDVEX Team";
        return new RenderedEmail(recipient, properties.getEnquiryReceiverEmail(), emailSubject, html, text);
    }

    public EmailDeliveryResult sendOutboxMessage(
            String requestId,
            String idempotencyKey,
            String purpose,
            String toEmail,
            String replyTo,
            String subject,
            String html,
            String text
    ) {
        return sendRaw(requestId, purpose, toEmail, subject, html, text, replyTo, idempotencyKey);
    }

    public EmailDeliveryResult sendEnquiryNotification(
            String enquiryId,
            String submitterName,
            String submitterEmail,
            String company,
            String subject,
            String message,
            Instant submittedAt
    ) {
        RenderedEmail e = buildEnquiryNotificationEmail(enquiryId, submitterName, submitterEmail, company, subject, message, submittedAt);
        return sendRaw(enquiryId, "ENQUIRY", e.toEmail(), e.subject(), e.html(), e.text(), e.replyTo(), "enquiry-" + enquiryId);
    }

    private EmailDeliveryResult sendRaw(
            String requestId,
            String purpose,
            String toEmail,
            String subject,
            String html,
            String text,
            String replyTo,
            String idempotencyKey
    ) {
        String maskedTo = maskEmail(toEmail);
        Instant attemptAt = Instant.now();
        EmailProvider provider = activeProvider();

        if (!properties.isEmailDeliveryEnabled()) {
            log.info("Email delivery skipped (EMAIL_DELIVERY_ENABLED=false; pending configuration) provider={} requestId={} purpose={} to={} at={}",
                    provider.providerName(), requestId, purpose, maskedTo, attemptAt);
            EmailDeliveryResult disabled = new EmailDeliveryResult(
                    false,
                    CODE_PENDING_EMAIL_CONFIG,
                    "Email notification is pending configuration.",
                    null, 0, CODE_EMAIL_DELIVERY_DISABLED, "email_delivery_disabled",
                    "Skipped " + provider.providerName() + " request because EMAIL_DELIVERY_ENABLED=false"
            );
            recordAttempt(requestId, purpose, maskedTo, disabled, attemptAt);
            return disabled;
        }

        EmailDeliveryResult result = provider.send(new EmailProvider.EmailMessage(
                requestId,
                purpose,
                toEmail,
                subject,
                text,
                html,
                replyTo,
                idempotencyKey
        ));
        recordAttempt(requestId, purpose, maskedTo, result, attemptAt);
        return result;
    }

    private void recordAttempt(String requestId, String purpose, String maskedTo, EmailDeliveryResult result, Instant at) {
        try {
            com.trendvex.backend.model.EmailDeliveryAttempt a = new com.trendvex.backend.model.EmailDeliveryAttempt();
            a.setId(UUID.randomUUID().toString());
            a.setRequestId(requestId != null ? requestId : UUID.randomUUID().toString());
            a.setPurpose(purpose != null ? purpose : "UNKNOWN");
            a.setMaskedRecipient(maskedTo);
            a.setSenderDomain(extractSenderDomain());
            a.setStatus(result.status());
            a.setErrorCode(result.delivered() ? "NONE" : result.failureCategory());
            a.setHttpStatus(result.httpStatus());
            a.setProviderMessageId(result.messageId());
            a.setFailureDetail(result.delivered() ? null : sanitizeReason(result.providerErrorMessage()));
            a.setCreatedAt(at);
            if (attemptRepo != null) {
                attemptRepo.save(a);
            }
            if (mongoAuthStore != null) {
                mongoAuthStore.saveDeliveryAttempt(a);
            }
        } catch (Exception ex) {
            log.debug("Delivery attempt audit write skipped (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public static String classifyResendError(int httpStatus, String errorName, String message) {
        String lower = ((errorName == null ? "" : errorName) + " " + (message == null ? "" : message)).toLowerCase(Locale.ROOT);
        if (httpStatus == 401 || lower.contains("invalid_api_key") || lower.contains("api key is invalid")) {
            return "INVALID_API_KEY";
        }
        if (httpStatus == 429 || lower.contains("rate_limit") || lower.contains("too many requests")) {
            return "RATE_LIMITED";
        }
        if (lower.contains("not verified") || lower.contains("domain is not verified")) {
            return CODE_EMAIL_DOMAIN_NOT_VERIFIED;
        }
        if (lower.contains("restricted") && lower.contains("api key")) {
            return "RESTRICTED_API_KEY";
        }
        if (lower.contains("suppressed") || lower.contains("bounced") || lower.contains("blocked")) {
            return "SUPPRESSED_RECIPIENT";
        }
        if (httpStatus == 422 && (lower.contains("from") || lower.contains("sender"))) {
            return "INVALID_SENDER";
        }
        if (httpStatus == 422 && (lower.contains("to") || lower.contains("recipient") || lower.contains("email"))) {
            return "INVALID_RECIPIENT";
        }
        return "PROVIDER_ERROR";
    }

    public static String maskEmail(String email) {
        if (email == null || email.isBlank()) return "***";
        int at = email.indexOf('@');
        if (at <= 0) return "***";
        String local = email.substring(0, at);
        String domain = email.substring(at);
        String prefix = local.length() <= 1 ? "*" : local.substring(0, 1);
        return prefix + "***" + domain;
    }

    private String sanitizeReason(String raw) {
        if (raw == null || raw.isBlank()) return "unknown";
        String clean = raw.replaceAll("https://script\\.google\\.com/macros/s/[^\\s]+", "[REDACTED_RELAY_URL]")
                .replaceAll("re_[A-Za-z0-9_\\-]{8,}", "[REDACTED_KEY]")
                .replaceAll("mongodb(\\+srv)?://[^\\s]+", "[REDACTED_URI]");
        return clean.length() > 240 ? clean.substring(0, 240) : clean;
    }

    private String row(String label, String val) {
        return "<tr><td style=\"padding:6px 0;color:#94a3b8;width:140px;vertical-align:top;\">" + label
                + "</td><td style=\"padding:6px 0;color:#f8fafc;font-weight:500;\">" + val + "</td></tr>";
    }

    private String wrapBrandHtml(String heading, String innerHtml) {
        return "<div style=\"background:#050b1d;padding:28px 16px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;\">"
                + "<div style=\"max-width:540px;margin:0 auto;background:#0b1224;border:1px solid #1e293b;border-radius:16px;padding:28px;\">"
                + "<div style=\"font-size:16px;font-weight:800;letter-spacing:3px;color:#ffffff;margin-bottom:18px;\">TREND<span style=\"color:#22d3ee;\">VEX</span></div>"
                + "<h1 style=\"font-size:20px;font-weight:700;color:#f8fafc;margin:0 0 16px;\">" + HtmlUtils.htmlEscape(heading) + "</h1>"
                + innerHtml
                + "</div></div>";
    }
}
