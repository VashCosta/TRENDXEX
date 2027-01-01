package com.trendvex.backend.service.email;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.provider.HttpJsonHelper;
import com.trendvex.backend.service.TransactionalEmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Google Apps Script MailApp Web App relay provider.
 * Flow: Spring Boot -> Google Apps Script (/exec) -> MailApp -> Recipient inbox.
 *
 * Security & honesty guarantees:
 * - Relay secret and deployment URL stay strictly server-side (never logged or returned to clients).
 * - Uses Java HttpClient with Redirect.NORMAL so Google's 302 -> script.googleusercontent.com GET handoff works cleanly.
 * - Never marks an accepted relay response as DELIVERED; returns RELAY_ACCEPTED.
 * - Handles invalid secret, quota exhaustion, malformed HTML responses, timeouts, and network errors.
 */
@Component
public class GoogleAppsScriptEmailProvider implements EmailProvider {

    public static final String PROVIDER_NAME = "APPS_SCRIPT";
    public static final String STATUS_RELAY_ACCEPTED = "RELAY_ACCEPTED";

    private static final Logger log = LoggerFactory.getLogger(GoogleAppsScriptEmailProvider.class);
    private static final Duration SEND_TIMEOUT = Duration.ofSeconds(15);
    private static final Duration HEALTH_TIMEOUT = Duration.ofSeconds(8);
    private static final long HEALTH_CACHE_TTL_MS = 60_000L;

    private final TrendvexProperties properties;
    private final HttpJsonHelper http;
    private volatile EmailHealthStatus cachedHealth;
    private volatile long cachedHealthAtMs;

    public GoogleAppsScriptEmailProvider(TrendvexProperties properties, HttpJsonHelper http) {
        this.properties = properties;
        this.http = http;
    }

    @Override
    public String providerName() {
        return PROVIDER_NAME;
    }

    @Override
    public String acceptedStatus() {
        return STATUS_RELAY_ACCEPTED;
    }

    @Override
    public boolean isConfigured() {
        String url = properties.getGoogleAppsScriptMailUrl();
        String secret = properties.getGoogleAppsScriptRelaySecret();
        return isValidUrl(url) && !secret.isEmpty();
    }

    @Override
    public String senderIdentifier() {
        return "apps-script-mailapp";
    }

    @Override
    public TransactionalEmailService.EmailDeliveryResult send(EmailMessage message) {
        String url = properties.getGoogleAppsScriptMailUrl();
        String secret = properties.getGoogleAppsScriptRelaySecret();
        String maskedTo = TransactionalEmailService.maskEmail(message.to());

        if (!isConfigured()) {
            log.warn("Apps Script email skipped (NOT_CONFIGURED) requestId={} purpose={} to={}",
                    message.requestId(), message.purpose(), maskedTo);
            return new TransactionalEmailService.EmailDeliveryResult(
                    false,
                    "FAILED_NOT_CONFIGURED",
                    "Google Apps Script email relay is not configured. Set GOOGLE_APPS_SCRIPT_MAIL_URL and GOOGLE_APPS_SCRIPT_RELAY_SECRET in backend environment.",
                    null, 0, "NOT_CONFIGURED", "not_configured",
                    "Missing or invalid GOOGLE_APPS_SCRIPT_MAIL_URL or GOOGLE_APPS_SCRIPT_RELAY_SECRET"
            );
        }

        // Exact JSON contract expected by Code.gs (secret is never logged)
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("secret", secret);
        payload.put("to", message.to());
        payload.put("subject", message.subject());
        payload.put("textBody", message.textBody());
        payload.put("htmlBody", message.htmlBody());
        payload.put("replyTo", message.replyTo() == null ? "" : message.replyTo());
        if (message.idempotencyKey() != null && !message.idempotencyKey().isBlank()) {
            payload.put("idempotencyKey", message.idempotencyKey().trim());
        }

        try {
            HttpJsonHelper.HttpResult res = http.postJson(url, payload, Map.of(), SEND_TIMEOUT);
            int status = res.statusCode();
            Map<String, Object> json = res.json() != null ? res.json() : Map.of();

            if (json.isEmpty()) {
                // Google Apps Script often returns an HTML login/error page if deployment access is not "Anyone"
                String bodySnippet = res.body() == null ? "" : res.body().toLowerCase(Locale.ROOT);
                boolean authPage = bodySnippet.contains("accounts.google.com") || bodySnippet.contains("sign in");
                String category = authPage ? "RELAY_ACCESS_DENIED" : "INVALID_RELAY_RESPONSE";
                String detail = authPage
                        ? "Google Apps Script Web App returned a sign-in page instead of JSON. Redeploy the Web App with 'Who has access: Anyone'."
                        : "Google Apps Script relay returned a non-JSON response (HTTP " + status + ").";
                log.error("Apps Script invalid response requestId={} purpose={} to={} httpStatus={} category={}",
                        message.requestId(), message.purpose(), maskedTo, status, category);
                return new TransactionalEmailService.EmailDeliveryResult(
                        false, "FAILED_PROVIDER_ERROR", detail, null, status, category, category, sanitize(detail, secret, url)
                );
            }

            boolean ok = Boolean.TRUE.equals(json.get("ok"));
            String relayStatus = str(json.get("status"));
            String code = str(json.get("code")).toUpperCase(Locale.ROOT);
            String errorMsg = str(json.get("error"));
            if (errorMsg.isEmpty()) {
                errorMsg = str(json.get("message"));
            }
            Integer remainingQuota = parseIntOrNull(json.get("remainingDailyQuota"));

            if (status >= 200 && status < 300 && ok) {
                String msgId = str(json.get("messageId"));
                if (msgId.isEmpty()) {
                    msgId = "gas-" + message.requestId();
                }
                boolean duplicate = Boolean.TRUE.equals(json.get("duplicate"));
                String detail = duplicate
                        ? "Duplicate send skipped by Google Apps Script relay (already accepted)."
                        : "Accepted by Google Apps Script MailApp relay; inbox delivery not independently verified.";
                log.info("Email accepted by Apps Script relay (RELAY_ACCEPTED) requestId={} purpose={} to={} httpStatus={} duplicate={} remainingQuota={} messageId={}",
                        message.requestId(), message.purpose(), maskedTo, status, duplicate,
                        remainingQuota != null ? remainingQuota : -1, msgId);
                return new TransactionalEmailService.EmailDeliveryResult(
                        true,
                        STATUS_RELAY_ACCEPTED,
                        detail,
                        msgId,
                        status,
                        "NONE",
                        null,
                        null
                );
            }

            String category = classifyRelayError(status, code, errorMsg, remainingQuota);
            String friendly = formatRelayError(category, status, errorMsg, remainingQuota);
            log.error("Apps Script relay rejected email requestId={} purpose={} to={} httpStatus={} category={} code={} remainingQuota={} reason={}",
                    message.requestId(), message.purpose(), maskedTo, status, category,
                    code.isEmpty() ? relayStatus : code,
                    remainingQuota != null ? remainingQuota : -1,
                    sanitize(errorMsg, secret, url));
            return new TransactionalEmailService.EmailDeliveryResult(
                    false,
                    "FAILED_PROVIDER_ERROR",
                    friendly,
                    null,
                    status,
                    category,
                    code.isEmpty() ? category : code,
                    sanitize(errorMsg.isEmpty() ? friendly : errorMsg, secret, url)
            );
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            boolean isTimeout = msg.toLowerCase(Locale.ROOT).contains("timed out")
                    || ex.getClass().getSimpleName().toLowerCase(Locale.ROOT).contains("timeout");
            String category = isTimeout ? "NETWORK_TIMEOUT" : "PROVIDER_ERROR";
            log.error("Apps Script relay transport error requestId={} purpose={} to={} category={} errorType={}",
                    message.requestId(), message.purpose(), maskedTo, category, ex.getClass().getSimpleName());
            return new TransactionalEmailService.EmailDeliveryResult(
                    false,
                    "FAILED_PROVIDER_ERROR",
                    isTimeout
                            ? "Google Apps Script email relay timed out. The job will be retried safely."
                            : "Unable to reach Google Apps Script email relay.",
                    null, 0, category, ex.getClass().getSimpleName(), sanitize(msg, secret, url)
            );
        }
    }

    @Override
    public EmailHealthStatus checkHealth(boolean forceRefresh) {
        if (!properties.isEmailDeliveryEnabled()) {
            return new EmailHealthStatus(PROVIDER_NAME, isConfigured(), false, false,
                    TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG,
                    "Email delivery is disabled (EMAIL_DELIVERY_ENABLED=false).", null);
        }
        if (!isConfigured()) {
            return new EmailHealthStatus(PROVIDER_NAME, false, false, false,
                    "NOT_CONFIGURED",
                    "Set GOOGLE_APPS_SCRIPT_MAIL_URL and GOOGLE_APPS_SCRIPT_RELAY_SECRET in backend environment.",
                    null);
        }
        long now = System.currentTimeMillis();
        EmailHealthStatus cached = cachedHealth;
        if (!forceRefresh && cached != null && (now - cachedHealthAtMs) < HEALTH_CACHE_TTL_MS) {
            return cached;
        }
        try {
            // Safe unauthenticated health check (Code.gs never exposes secret or properties)
            HttpJsonHelper.HttpResult res = http.get(
                    properties.getGoogleAppsScriptMailUrl(),
                    Map.of("action", "health"),
                    Map.of(),
                    HEALTH_TIMEOUT
            );
            Map<String, Object> json = res.json() != null ? res.json() : Map.of();
            if (res.statusCode() >= 200 && res.statusCode() < 300 && Boolean.TRUE.equals(json.get("ok"))) {
                Integer quota = parseIntOrNull(json.get("remainingDailyQuota"));
                boolean hasQuota = quota == null || quota > 0;
                EmailHealthStatus computed = new EmailHealthStatus(
                        PROVIDER_NAME,
                        true,
                        true,
                        hasQuota,
                        hasQuota ? "READY" : "QUOTA_EXCEEDED",
                        hasQuota
                                ? "Google Apps Script MailApp relay is reachable."
                                : "Google Apps Script daily MailApp quota is exhausted.",
                        quota
                );
                cachedHealth = computed;
                cachedHealthAtMs = now;
                return computed;
            }
            EmailHealthStatus fail = new EmailHealthStatus(
                    PROVIDER_NAME, true, false, false,
                    "UNHEALTHY",
                    "Google Apps Script health check returned HTTP " + res.statusCode() + ".",
                    null
            );
            cachedHealth = fail;
            cachedHealthAtMs = now;
            return fail;
        } catch (Exception ex) {
            return new EmailHealthStatus(
                    PROVIDER_NAME, true, false, false,
                    "NETWORK_ERROR",
                    "Unable to reach Google Apps Script health check (" + ex.getClass().getSimpleName() + ").",
                    null
            );
        }
    }

    public static String classifyRelayError(int httpStatus, String code, String message, Integer remainingQuota) {
        String c = code == null ? "" : code.toUpperCase(Locale.ROOT);
        String lower = (c + " " + (message == null ? "" : message)).toLowerCase(Locale.ROOT);
        if (httpStatus == 401 || httpStatus == 403
                || c.equals("UNAUTHORIZED") || c.equals("INVALID_SECRET")
                || lower.contains("invalid secret") || lower.contains("unauthorized")) {
            return "INVALID_RELAY_SECRET";
        }
        if ((remainingQuota != null && remainingQuota <= 0)
                || c.equals("QUOTA_EXCEEDED")
                || lower.contains("quota") || lower.contains("service invoked too many times") || lower.contains("limit exceeded")) {
            return "QUOTA_EXCEEDED";
        }
        if (c.equals("INVALID_RECIPIENT") || lower.contains("invalid recipient") || lower.contains("invalid email")) {
            return "INVALID_RECIPIENT";
        }
        if (c.equals("INVALID_SUBJECT") || lower.contains("subject is required")) {
            return "INVALID_SUBJECT";
        }
        if (c.equals("RELAY_NOT_CONFIGURED")) {
            return "RELAY_NOT_CONFIGURED";
        }
        if (httpStatus == 429 || lower.contains("rate limit")) {
            return "RATE_LIMITED";
        }
        return "PROVIDER_ERROR";
    }

    private String formatRelayError(String category, int httpStatus, String rawMsg, Integer remainingQuota) {
        return switch (category) {
            case "INVALID_RELAY_SECRET" ->
                    "Google Apps Script relay rejected the request secret (check GOOGLE_APPS_SCRIPT_RELAY_SECRET and TRENDVEX_RELAY_SECRET).";
            case "QUOTA_EXCEEDED" ->
                    "Google Apps Script MailApp daily sending quota is exhausted"
                            + (remainingQuota != null ? " (remaining: " + remainingQuota + ")." : ".");
            case "INVALID_RECIPIENT" ->
                    "The recipient email address was rejected as invalid by the email relay.";
            case "INVALID_SUBJECT" ->
                    "Email subject was rejected as invalid by the email relay.";
            case "RELAY_NOT_CONFIGURED" ->
                    "TRENDVEX_RELAY_SECRET is not configured in Google Apps Script Script Properties.";
            default ->
                    "Google Apps Script email relay returned an error (HTTP " + httpStatus + ")"
                            + (rawMsg == null || rawMsg.isBlank() ? "." : ": " + sanitize(rawMsg, "", ""));
        };
    }

    private boolean isValidUrl(String url) {
        if (url == null || url.isBlank()) return false;
        try {
            URI u = URI.create(url.trim());
            String scheme = u.getScheme() == null ? "" : u.getScheme().toLowerCase(Locale.ROOT);
            return ("https".equals(scheme) || "http".equals(scheme)) && u.getHost() != null && !u.getHost().isBlank();
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }

    private Integer parseIntOrNull(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(o).trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String sanitize(String raw, String secret, String url) {
        if (raw == null || raw.isBlank()) return "unknown";
        String clean = raw;
        if (secret != null && !secret.isEmpty()) {
            clean = clean.replace(secret, "[REDACTED_SECRET]");
        }
        if (url != null && !url.isEmpty()) {
            clean = clean.replace(url, "[REDACTED_RELAY_URL]");
        }
        clean = clean.replaceAll("https://script\\.google\\.com/macros/s/[^\\s]+", "[REDACTED_RELAY_URL]")
                .replaceAll("re_[A-Za-z0-9_\\-]{8,}", "[REDACTED_KEY]")
                .replaceAll("mongodb(\\+srv)?://[^\\s]+", "[REDACTED_URI]");
        return clean.length() > 240 ? clean.substring(0, 240) : clean;
    }
}
