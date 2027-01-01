package com.trendvex.backend.controller;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.model.ContactEnquiry;
import com.trendvex.backend.model.EmailOutboxItem;
import com.trendvex.backend.repository.ContactEnquiryRepository;
import com.trendvex.backend.repository.EmailOutboxRepository;
import com.trendvex.backend.service.EmailOutboxWorkerService;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Admin-only enquiry & email outbox management endpoints.
 * Strictly requires authenticated user with ADMIN role OR email in ADMIN_EMAILS.
 * Returns 401 when unauthenticated and 403 Forbidden for ordinary users.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminEnquiryController {

    private final ContactEnquiryRepository enquiryRepo;
    private final EmailOutboxRepository outboxRepo;
    private final EmailOutboxWorkerService outboxWorker;
    private final TrendvexProperties properties;

    public AdminEnquiryController(
            ContactEnquiryRepository enquiryRepo,
            EmailOutboxRepository outboxRepo,
            EmailOutboxWorkerService outboxWorker,
            TrendvexProperties properties
    ) {
        this.enquiryRepo = enquiryRepo;
        this.outboxRepo = outboxRepo;
        this.outboxWorker = outboxWorker;
        this.properties = properties;
    }

    @GetMapping("/enquiries")
    public Map<String, Object> listEnquiries(
            Authentication authentication,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "status", required = false) String status
    ) {
        requireAdmin(authentication);
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String st = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);

        List<ContactEnquiry> all = enquiryRepo.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));

        long delivered = 0, apiAccepted = 0, relayAccepted = 0, pending = 0, failed = 0, bounced = 0;
        for (ContactEnquiry e : all) {
            String s = e.getEmailDeliveryStatus() == null ? "PENDING" : e.getEmailDeliveryStatus().toUpperCase(Locale.ROOT);
            switch (s) {
                case "DELIVERED" -> delivered++;
                case "RELAY_ACCEPTED" -> relayAccepted++;
                case "API_ACCEPTED" -> apiAccepted++;
                case "BOUNCED" -> bounced++;
                case "FAILED", "FAILED_PROVIDER_ERROR", "DEAD_LETTER", "EMAIL_DOMAIN_NOT_VERIFIED" -> failed++;
                default -> pending++;
            }
        }

        List<Map<String, Object>> filtered = all.stream()
                .filter(e -> {
                    if (!st.isEmpty() && !"ALL".equals(st)) {
                        String cur = e.getEmailDeliveryStatus() == null ? "PENDING" : e.getEmailDeliveryStatus().toUpperCase(Locale.ROOT);
                        if (!cur.equals(st)) return false;
                    }
                    if (!q.isEmpty()) {
                        String hay = (safe(e.getName()) + " " + safe(e.getEmail()) + " " + safe(e.getCompany())
                                + " " + safe(e.getSubject()) + " " + safe(e.getMessage())).toLowerCase(Locale.ROOT);
                        if (!hay.contains(q)) return false;
                    }
                    return true;
                })
                .map(this::toEnquiryDto)
                .toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", all.size());
        out.put("filtered_count", filtered.size());
        out.put("summary", Map.of(
                "delivered", delivered,
                "relay_accepted", relayAccepted,
                "api_accepted", apiAccepted + relayAccepted,
                "pending", pending,
                "failed", failed,
                "bounced", bounced
        ));
        out.put("enquiries", filtered);
        return out;
    }

    @PostMapping("/enquiries/{id}/retry")
    public Map<String, Object> retryEnquiryNotification(
            Authentication authentication,
            @PathVariable("id") String id
    ) {
        requireAdmin(authentication);
        ContactEnquiry enquiry = enquiryRepo.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enquiry not found."));

        EmailOutboxItem item = outboxWorker.manualRetryForEnquiry(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No outbox job found for this enquiry."));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ok", true);
        out.put("enquiry_id", enquiry.getId());
        out.put("outbox_id", item.getId());
        out.put("status", item.getStatus());
        out.put("attempts", item.getAttempts());
        out.put("provider_message_id", item.getProviderMessageId());
        out.put("last_error", item.getLastErrorMessage());
        return out;
    }

    @GetMapping("/outbox")
    public Map<String, Object> listOutbox(Authentication authentication) {
        requireAdmin(authentication);
        List<Map<String, Object>> items = outboxRepo.findTop100ByOrderByCreatedAtDesc().stream()
                .map(this::toOutboxDto)
                .toList();
        return Map.of("count", items.size(), "items", items);
    }

    private AppUser requireAdmin(Authentication auth) {
        AppUser user = AuthController.requireUser(auth);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.getRole()) || properties.isAdminEmail(user.getEmail());
        if (!isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Admin authorization required.");
        }
        return user;
    }

    private Map<String, Object> toEnquiryDto(ContactEnquiry e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("name", e.getName());
        m.put("email", e.getEmail());
        m.put("company", e.getCompany());
        m.put("subject", e.getSubject() != null ? e.getSubject() : e.getServiceInterest());
        m.put("message", e.getMessage());
        m.put("receiver_email", e.getReceiverEmail());
        m.put("email_delivery_status", e.getEmailDeliveryStatus());
        m.put("email_delivery_detail", e.getEmailDeliveryDetail());
        m.put("email_provider_message_id", e.getEmailProviderMessageId());
        m.put("email_notification_pending", e.isEmailNotificationPending());
        m.put("email_retry_count", e.getEmailRetryCount());
        m.put("email_next_retry_at", e.getEmailNextRetryAt() != null ? e.getEmailNextRetryAt().toString() : null);
        m.put("created_at", e.getCreatedAt() != null ? e.getCreatedAt().toString() : null);
        return m;
    }

    private Map<String, Object> toOutboxDto(EmailOutboxItem item) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", item.getId());
        m.put("idempotency_key", item.getIdempotencyKey());
        m.put("job_type", item.getJobType());
        m.put("related_entity_id", item.getRelatedEntityId());
        m.put("recipient_email", item.getRecipientEmail());
        m.put("reply_to_email", item.getReplyToEmail());
        m.put("subject", item.getSubject());
        m.put("status", item.getStatus());
        m.put("attempts", item.getAttempts());
        m.put("max_attempts", item.getMaxAttempts());
        m.put("provider_message_id", item.getProviderMessageId());
        m.put("last_error_code", item.getLastErrorCode());
        m.put("last_error_message", item.getLastErrorMessage());
        m.put("api_accepted_at", item.getApiAcceptedAt() != null ? item.getApiAcceptedAt().toString() : null);
        m.put("delivered_at", item.getDeliveredAt() != null ? item.getDeliveredAt().toString() : null);
        m.put("bounced_at", item.getBouncedAt() != null ? item.getBouncedAt().toString() : null);
        m.put("next_attempt_at", item.getNextAttemptAt() != null ? item.getNextAttemptAt().toString() : null);
        m.put("created_at", item.getCreatedAt() != null ? item.getCreatedAt().toString() : null);
        return m;
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
