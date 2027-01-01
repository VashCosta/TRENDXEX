package com.trendvex.backend.service.email;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.provider.HttpJsonHelper;
import com.trendvex.backend.service.TransactionalEmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Optional Resend HTTPS API email provider (active only when EMAIL_PROVIDER=RESEND).
 * Kept for seamless future switch once a custom sending domain is verified.
 */
@Component
public class ResendEmailProvider implements EmailProvider {

    public static final String PROVIDER_NAME = "RESEND";
    public static final String STATUS_API_ACCEPTED = "API_ACCEPTED";

    private static final Logger log = LoggerFactory.getLogger(ResendEmailProvider.class);
    private static final String RESEND_EMAILS_ENDPOINT = "https://api.resend.com/emails";
    private static final String RESEND_DOMAINS_ENDPOINT = "https://api.resend.com/domains";
    private static final long DOMAIN_CACHE_TTL_MS = 60_000L;

    private final TrendvexProperties properties;
    private final HttpJsonHelper http;
    private volatile TransactionalEmailService.ProviderDomainStatus cachedDomainStatus;
    private volatile long cachedDomainStatusAtMs;

    public ResendEmailProvider(TrendvexProperties properties, HttpJsonHelper http) {
        this.properties = properties;
        this.http = http;
    }

    @Override
    public String providerName() {
        return PROVIDER_NAME;
    }

    @Override
    public String acceptedStatus() {
        return STATUS_API_ACCEPTED;
    }

    @Override
    public boolean isConfigured() {
        return !properties.getEmailProviderApiKey().isEmpty()
                && !properties.getEmailFromAddress().isEmpty();
    }

    @Override
    public String senderIdentifier() {
        return extractSenderDomain();
    }

    public String extractSenderDomain() {
        String from = properties.getEmailFromAddress();
        if (from == null || from.isBlank()) return "";
        String addr = from;
        int lt = from.indexOf('<');
        int gt = from.indexOf('>');
        if (lt >= 0 && gt > lt) {
            addr = from.substring(lt + 1, gt);
        }
        int at = addr.lastIndexOf('@');
        return at >= 0 ? addr.substring(at + 1).trim().toLowerCase(Locale.ROOT) : "";
    }

    @Override
    public TransactionalEmailService.EmailDeliveryResult send(EmailMessage message) {
        String maskedTo = TransactionalEmailService.maskEmail(message.to());
        if (!isConfigured()) {
            log.warn("Resend email delivery skipped (NOT_CONFIGURED) requestId={} purpose={} to={}",
                    message.requestId(), message.purpose(), maskedTo);
            return new TransactionalEmailService.EmailDeliveryResult(
                    false,
                    "FAILED_NOT_CONFIGURED",
                    "Transactional email provider is not configured. Set EMAIL_PROVIDER_API_KEY and EMAIL_FROM_ADDRESS in backend environment.",
                    null, 0, "NOT_CONFIGURED", "not_configured", "Missing EMAIL_PROVIDER_API_KEY or EMAIL_FROM_ADDRESS"
            );
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("from", properties.getEmailFromAddress());
        payload.put("to", List.of(message.to()));
        payload.put("subject", message.subject());
        payload.put("html", message.htmlBody());
        payload.put("text", message.textBody());
        if (message.replyTo() != null && !message.replyTo().isBlank()) {
            payload.put("reply_to", message.replyTo());
        }

        try {
            Map<String, String> headers = new LinkedHashMap<>();
            headers.put("Authorization", "Bearer " + properties.getEmailProviderApiKey());
            if (message.idempotencyKey() != null && !message.idempotencyKey().isBlank()) {
                headers.put("Idempotency-Key", message.idempotencyKey().trim());
            }
            HttpJsonHelper.HttpResult res = http.postJson(
                    RESEND_EMAILS_ENDPOINT,
                    payload,
                    headers,
                    Duration.ofSeconds(12)
            );
            int status = res.statusCode();
            Map<String, Object> json = res.json() != null ? res.json() : Map.of();

            if (status >= 200 && status < 300) {
                String msgId = json.get("id") != null ? String.valueOf(json.get("id")) : null;
                log.info("Email accepted by Resend (API_ACCEPTED) requestId={} purpose={} to={} httpStatus={} messageId={}",
                        message.requestId(), message.purpose(), maskedTo, status, msgId != null ? msgId : "missing");
                return new TransactionalEmailService.EmailDeliveryResult(
                        true, STATUS_API_ACCEPTED,
                        "Email accepted by Resend API (awaiting webhook delivery confirmation).",
                        msgId, status, "NONE", null, null
                );
            }

            String errName = json.get("name") != null ? String.valueOf(json.get("name")) : "provider_error";
            String errMsg = json.get("message") != null ? String.valueOf(json.get("message")) : ("HTTP " + status);
            String category = TransactionalEmailService.classifyResendError(status, errName, errMsg);
            String userDetail = formatUserFriendlyError(category, status, errMsg);
            String deliveryStatus = TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED.equals(category)
                    ? TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED
                    : "FAILED_PROVIDER_ERROR";

            log.error("Email rejected by Resend requestId={} purpose={} to={} httpStatus={} category={} errorName={} reason={}",
                    message.requestId(), message.purpose(), maskedTo, status, category, errName, sanitize(errMsg));

            return new TransactionalEmailService.EmailDeliveryResult(
                    false, deliveryStatus, userDetail, null,
                    status, category, errName, sanitize(errMsg)
            );
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            boolean isTimeout = msg.toLowerCase(Locale.ROOT).contains("timed out")
                    || ex.getClass().getSimpleName().toLowerCase(Locale.ROOT).contains("timeout");
            String category = isTimeout ? "NETWORK_TIMEOUT" : "PROVIDER_ERROR";
            log.error("Resend transport error requestId={} purpose={} to={} category={} errorType={}",
                    message.requestId(), message.purpose(), maskedTo, category, ex.getClass().getSimpleName());
            return new TransactionalEmailService.EmailDeliveryResult(
                    false,
                    "FAILED_PROVIDER_ERROR",
                    isTimeout
                            ? "Email provider connection timed out. Please try again in a moment."
                            : "Unable to reach transactional email provider.",
                    null, 0, category, ex.getClass().getSimpleName(), sanitize(msg)
            );
        }
    }

    @Override
    public EmailHealthStatus checkHealth(boolean forceRefresh) {
        TransactionalEmailService.ProviderDomainStatus ds = checkDomainStatus(forceRefresh);
        return new EmailHealthStatus(
                PROVIDER_NAME,
                ds.apiKeyConfigured() && ds.senderConfigured(),
                ds.apiKeyValid(),
                ds.senderDomainVerified(),
                ds.status(),
                ds.detail(),
                null
        );
    }

    public TransactionalEmailService.ProviderDomainStatus checkDomainStatus(boolean forceRefresh) {
        String senderDomain = extractSenderDomain();
        if (!properties.isEmailDeliveryEnabled()) {
            return new TransactionalEmailService.ProviderDomainStatus(
                    !properties.getEmailProviderApiKey().isEmpty(),
                    false,
                    !properties.getEmailFromAddress().isEmpty(),
                    senderDomain,
                    false,
                    0,
                    TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG,
                    "Email notification is pending configuration (EMAIL_DELIVERY_ENABLED=false)."
            );
        }
        long now = System.currentTimeMillis();
        TransactionalEmailService.ProviderDomainStatus cached = cachedDomainStatus;
        if (!forceRefresh && cached != null && (now - cachedDomainStatusAtMs) < DOMAIN_CACHE_TTL_MS) {
            return cached;
        }
        boolean hasKey = !properties.getEmailProviderApiKey().isEmpty();
        boolean hasFrom = !properties.getEmailFromAddress().isEmpty();
        if (!hasKey || !hasFrom) {
            TransactionalEmailService.ProviderDomainStatus missing = new TransactionalEmailService.ProviderDomainStatus(
                    hasKey, false, hasFrom, senderDomain, false, 0,
                    "NOT_CONFIGURED", "Set EMAIL_PROVIDER_API_KEY and EMAIL_FROM_ADDRESS in backend environment.");
            cachedDomainStatus = missing;
            cachedDomainStatusAtMs = now;
            return missing;
        }
        try {
            HttpJsonHelper.HttpResult res = http.get(
                    RESEND_DOMAINS_ENDPOINT,
                    Map.of(),
                    Map.of("Authorization", "Bearer " + properties.getEmailProviderApiKey()),
                    Duration.ofSeconds(6)
            );
            TransactionalEmailService.ProviderDomainStatus computed;
            if (res.statusCode() == 401) {
                computed = new TransactionalEmailService.ProviderDomainStatus(true, false, true, senderDomain, false, 0,
                        "INVALID_API_KEY", "Resend rejected EMAIL_PROVIDER_API_KEY (HTTP 401).");
            } else if (res.statusCode() < 200 || res.statusCode() >= 300) {
                computed = new TransactionalEmailService.ProviderDomainStatus(true, false, true, senderDomain, false, 0,
                        "PROVIDER_ERROR", "Resend domains check returned HTTP " + res.statusCode() + ".");
            } else {
                Object rawData = res.json() != null ? res.json().get("data") : null;
                int count = 0;
                boolean verified = false;
                if (rawData instanceof List<?> list) {
                    count = list.size();
                    for (Object item : list) {
                        if (item instanceof Map<?, ?> m) {
                            String dName = m.get("name") != null ? String.valueOf(m.get("name")).trim().toLowerCase(Locale.ROOT) : "";
                            String dStatus = m.get("status") != null ? String.valueOf(m.get("status")).trim().toLowerCase(Locale.ROOT) : "";
                            if ((dName.equals(senderDomain) || senderDomain.endsWith("." + dName)) && "verified".equals(dStatus)) {
                                verified = true;
                                break;
                            }
                        }
                    }
                }
                if (verified) {
                    computed = new TransactionalEmailService.ProviderDomainStatus(true, true, true, senderDomain, true, count,
                            "VERIFIED", "Sender domain '" + senderDomain + "' is verified in Resend.");
                } else {
                    String msg = count == 0
                            ? "API key is valid, but 0 domains are registered in Resend. Add and verify '" + senderDomain + "' at https://resend.com/domains."
                            : "Sender domain '" + senderDomain + "' is not yet verified in Resend. Complete DNS verification at https://resend.com/domains.";
                    computed = new TransactionalEmailService.ProviderDomainStatus(true, true, true, senderDomain, false, count,
                            TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED, msg);
                }
            }
            cachedDomainStatus = computed;
            cachedDomainStatusAtMs = now;
            return computed;
        } catch (Exception ex) {
            return new TransactionalEmailService.ProviderDomainStatus(true, false, true, senderDomain, false, 0,
                    "NETWORK_ERROR", "Unable to reach Resend domains endpoint (" + ex.getClass().getSimpleName() + ").");
        }
    }

    private String formatUserFriendlyError(String category, int httpStatus, String rawMsg) {
        return switch (category) {
            case TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED ->
                    "Email sending domain '" + extractSenderDomain() + "' is not yet verified in Resend (EMAIL_DOMAIN_NOT_VERIFIED). Complete DNS verification at resend.com/domains.";
            case "INVALID_API_KEY" ->
                    "Email provider rejected the configured API key (HTTP " + httpStatus + ").";
            case "RESTRICTED_API_KEY" ->
                    "Email provider API key does not have permission to send emails.";
            case "INVALID_SENDER" ->
                    "Configured sender address (EMAIL_FROM_ADDRESS) was rejected by Resend.";
            case "INVALID_RECIPIENT" ->
                    "The email address entered was rejected as invalid by the email provider.";
            case "SUPPRESSED_RECIPIENT" ->
                    "This recipient address is currently suppressed by the email provider.";
            case "RATE_LIMITED" ->
                    "Email provider rate limit reached. Please wait a moment and try again.";
            default ->
                    "Email provider rejected the delivery request (HTTP " + httpStatus + "): " + sanitize(rawMsg);
        };
    }

    private String sanitize(String raw) {
        if (raw == null || raw.isBlank()) return "unknown";
        String clean = raw.replaceAll("re_[A-Za-z0-9_\\-]{8,}", "[REDACTED_KEY]")
                .replaceAll("mongodb(\\+srv)?://[^\\s]+", "[REDACTED_URI]");
        return clean.length() > 240 ? clean.substring(0, 240) : clean;
    }
}
