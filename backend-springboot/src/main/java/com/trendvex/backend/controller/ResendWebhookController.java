package com.trendvex.backend.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.model.EmailOutboxItem;
import com.trendvex.backend.model.ResendWebhookEvent;
import com.trendvex.backend.repository.EmailOutboxRepository;
import com.trendvex.backend.repository.ResendWebhookEventRepository;
import com.trendvex.backend.service.EmailOutboxWorkerService;
import com.trendvex.backend.service.MongoAuthStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

/**
 * Signed Resend (Svix) webhook handler for delivery/bounce/complaint confirmation.
 * - Rejects missing/invalid HMAC-SHA256 signatures with HTTP 401.
 * - Enforces 5-minute timestamp replay window.
 * - Handles duplicate svix-id events idempotently (HTTP 200 duplicate=true).
 * - Transitions outbox & enquiry strictly on verified events (API_ACCEPTED -> DELIVERED | BOUNCED | FAILED).
 */
@RestController
@RequestMapping("/api/webhooks")
public class ResendWebhookController {

    private static final Logger log = LoggerFactory.getLogger(ResendWebhookController.class);
    private static final long MAX_CLOCK_SKEW_SECONDS = 300L;

    private final TrendvexProperties properties;
    private final ResendWebhookEventRepository eventRepo;
    private final EmailOutboxRepository outboxRepo;
    private final EmailOutboxWorkerService outboxWorker;
    private final MongoAuthStoreService mongoAuthStore;
    private final ObjectMapper objectMapper;

    public ResendWebhookController(
            TrendvexProperties properties,
            ResendWebhookEventRepository eventRepo,
            EmailOutboxRepository outboxRepo,
            EmailOutboxWorkerService outboxWorker,
            MongoAuthStoreService mongoAuthStore,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.eventRepo = eventRepo;
        this.outboxRepo = outboxRepo;
        this.outboxWorker = outboxWorker;
        this.mongoAuthStore = mongoAuthStore;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/resend")
    public ResponseEntity<Map<String, Object>> handleResendWebhook(
            @RequestBody String rawBody,
            @RequestHeader(name = "svix-id", required = false) String svixId,
            @RequestHeader(name = "svix-timestamp", required = false) String svixTimestamp,
            @RequestHeader(name = "svix-signature", required = false) String svixSignature
    ) {
        String secret = properties.getResendWebhookSecret();
        if (secret.isBlank()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("ok", false, "detail", "Webhook signing secret (RESEND_WEBHOOK_SECRET) is not configured."));
        }
        if (svixId == null || svixId.isBlank() || svixTimestamp == null || svixTimestamp.isBlank()
                || svixSignature == null || svixSignature.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("ok", false, "detail", "Missing webhook signature headers."));
        }
        if (!verifySvixSignature(secret, svixId, svixTimestamp, rawBody, svixSignature)) {
            log.warn("Rejected Resend webhook with invalid signature svixId={}", svixId);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("ok", false, "detail", "Invalid webhook signature."));
        }

        Map<String, Object> payload;
        try {
            payload = objectMapper.readValue(rawBody, new TypeReference<>() {});
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "detail", "Invalid webhook JSON."));
        }

        String eventType = payload.get("type") != null ? String.valueOf(payload.get("type")) : "unknown";
        String emailId = null;
        if (payload.get("data") instanceof Map<?, ?> dataMap && dataMap.get("email_id") != null) {
            emailId = String.valueOf(dataMap.get("email_id"));
        }

        String mappedStatus = switch (eventType) {
            case "email.sent" -> EmailOutboxItem.STATUS_API_ACCEPTED;
            case "email.delivered" -> EmailOutboxItem.STATUS_DELIVERED;
            case "email.bounced" -> EmailOutboxItem.STATUS_BOUNCED;
            case "email.complained" -> EmailOutboxItem.STATUS_FAILED;
            default -> null;
        };

        // Atomic duplicate suppression via unique _id (svixId) insert
        ResendWebhookEvent evt = new ResendWebhookEvent();
        evt.setSvixId(svixId);
        evt.setEventType(eventType);
        evt.setProviderMessageId(emailId);
        evt.setAppliedStatus(mappedStatus);
        evt.setReceivedAt(Instant.now());
        if (!eventRepo.insertIfAbsent(evt)) {
            return ResponseEntity.ok(Map.of("ok", true, "duplicate", true, "svix_id", svixId));
        }

        if (emailId != null && mappedStatus != null) {
            Optional<EmailOutboxItem> outboxOpt = outboxRepo.findFirstByProviderMessageId(emailId);
            if (outboxOpt.isPresent()) {
                EmailOutboxItem item = outboxOpt.get();
                Instant now = Instant.now();
                item.setStatus(mappedStatus);
                if (EmailOutboxItem.STATUS_DELIVERED.equals(mappedStatus)) {
                    item.setDeliveredAt(now);
                    item.setLastErrorCode(null);
                    item.setLastErrorMessage(null);
                } else if (EmailOutboxItem.STATUS_BOUNCED.equals(mappedStatus)) {
                    item.setBouncedAt(now);
                    item.setLastErrorCode("BOUNCED");
                    item.setLastErrorMessage("Recipient mail server bounced this message.");
                } else if (EmailOutboxItem.STATUS_FAILED.equals(mappedStatus)) {
                    item.setLastErrorCode("COMPLAINED");
                    item.setLastErrorMessage("Recipient marked this email as spam/complaint.");
                }
                item.setUpdatedAt(now);
                outboxRepo.save(item);
                if (mongoAuthStore != null) {
                    mongoAuthStore.saveOutboxItem(item);
                }
                outboxWorker.syncRelatedEnquiry(item);
            }
        }

        log.info("Processed signed Resend webhook svixId={} type={} emailId={} appliedStatus={}",
                svixId, eventType, emailId, mappedStatus);

        return ResponseEntity.ok(Map.of(
                "ok", true,
                "duplicate", false,
                "event_type", eventType,
                "applied_status", mappedStatus != null ? mappedStatus : "IGNORED"
        ));
    }

    public static boolean verifySvixSignature(
            String secret,
            String svixId,
            String svixTimestamp,
            String rawBody,
            String svixSignatureHeader
    ) {
        try {
            long ts = Long.parseLong(svixTimestamp.trim());
            long nowSec = Instant.now().getEpochSecond();
            if (Math.abs(nowSec - ts) > MAX_CLOCK_SKEW_SECONDS) {
                return false;
            }
            String cleanSecret = secret.startsWith("whsec_") ? secret.substring(6) : secret;
            byte[] keyBytes;
            try {
                keyBytes = Base64.getDecoder().decode(cleanSecret);
            } catch (IllegalArgumentException e) {
                keyBytes = cleanSecret.getBytes(StandardCharsets.UTF_8);
            }
            String signedContent = svixId + "." + svixTimestamp + "." + rawBody;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keyBytes, "HmacSHA256"));
            String expectedB64 = Base64.getEncoder().encodeToString(mac.doFinal(signedContent.getBytes(StandardCharsets.UTF_8)));

            for (String part : svixSignatureHeader.trim().split("\\s+")) {
                String[] kv = part.split(",", 2);
                if (kv.length == 2 && "v1".equals(kv[0])) {
                    if (MessageDigest.isEqual(
                            expectedB64.getBytes(StandardCharsets.UTF_8),
                            kv[1].trim().getBytes(StandardCharsets.UTF_8))) {
                        return true;
                    }
                }
            }
            return false;
        } catch (Exception ex) {
            return false;
        }
    }
}
