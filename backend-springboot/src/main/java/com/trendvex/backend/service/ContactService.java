package com.trendvex.backend.service;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.dto.ContactEnquiryRequest;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.ContactEnquiry;
import com.trendvex.backend.repository.ContactEnquiryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);
    private static final int MAX_ENQUIRIES_PER_10_MIN = 5;
    private static final long WINDOW_MS = 10 * 60 * 1000L;

    private final ContactEnquiryRepository repository;
    private final TransactionalEmailService emailService;
    private final TrendvexProperties properties;
    private final MongoAuthStoreService mongoAuthStore;
    private final EmailOutboxWorkerService outboxWorker;
    private final ConcurrentHashMap<String, Deque<Long>> rateBuckets = new ConcurrentHashMap<>();

    public ContactService(
            ContactEnquiryRepository repository,
            TransactionalEmailService emailService,
            TrendvexProperties properties
    ) {
        this(repository, emailService, properties, null, null);
    }

    public ContactService(
            ContactEnquiryRepository repository,
            TransactionalEmailService emailService,
            TrendvexProperties properties,
            MongoAuthStoreService mongoAuthStore
    ) {
        this(repository, emailService, properties, mongoAuthStore, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public ContactService(
            ContactEnquiryRepository repository,
            TransactionalEmailService emailService,
            TrendvexProperties properties,
            MongoAuthStoreService mongoAuthStore,
            EmailOutboxWorkerService outboxWorker
    ) {
        this.repository = repository;
        this.emailService = emailService;
        this.properties = properties;
        this.mongoAuthStore = mongoAuthStore;
        this.outboxWorker = outboxWorker;
    }

    public Map<String, Object> submitEnquiry(ContactEnquiryRequest req) {
        return submitEnquiry(req, "unknown");
    }

    public Map<String, Object> submitEnquiry(ContactEnquiryRequest req, String clientIp) {
        // Anti-spam honeypot: if hidden field is populated, reject silently
        if (req.getWebsite() != null && !req.getWebsite().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enquiry submission rejected by spam filter.");
        }

        String subject = req.resolveSubject();
        if (subject.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enquiry subject is required.");
        }

        enforceRateLimit(clientIp == null ? "unknown" : clientIp);

        Instant now = Instant.now();
        String id = UUID.randomUUID().toString();
        String receiver = properties.getEnquiryReceiverEmail();
        String company = req.getCompany() == null ? "" : req.getCompany().trim();

        ContactEnquiry enquiry = new ContactEnquiry();
        enquiry.setId(id);
        enquiry.setName(req.getName().trim());
        enquiry.setEmail(req.getEmail().trim());
        enquiry.setCompany(company.isBlank() ? null : company);
        enquiry.setSubject(subject);
        enquiry.setServiceInterest(subject.length() > 150 ? subject.substring(0, 150) : subject);
        enquiry.setMessage(req.getMessage().trim());
        enquiry.setReceiverEmail(receiver);
        enquiry.setSubmittedIp(clientIp);
        enquiry.setCreatedAt(now);
        enquiry.setEmailDeliveryStatus("PENDING");
        enquiry.setEmailNotificationPending(true);
        enquiry.setEmailRetryCount(0);

        // 1. ALWAYS persist enquiry FIRST before any outbound email attempt
        repository.save(enquiry);
        if (mongoAuthStore != null) {
            mongoAuthStore.saveEnquiry(enquiry);
        }

        // 2. If outbox worker is wired, enqueue durable outbox job (idempotent) so delivery is never lost
        if (outboxWorker != null) {
            TransactionalEmailService.RenderedEmail rendered = emailService.buildEnquiryNotificationEmail(
                    id,
                    enquiry.getName(),
                    enquiry.getEmail(),
                    enquiry.getCompany(),
                    subject,
                    enquiry.getMessage(),
                    now
            );
            com.trendvex.backend.model.EmailOutboxItem job = outboxWorker.enqueue(
                    "enquiry-notif-" + id,
                    "ENQUIRY_NOTIFICATION",
                    "ENQUIRY",
                    id,
                    rendered.toEmail(),
                    rendered.replyTo(),
                    rendered.subject(),
                    rendered.html(),
                    rendered.text()
            );

            // Fast non-blocking path: if email delivery is disabled locally, leave PENDING (zero network call).
            // When enabled, attempt async-friendly single shot now only if configured; failures retry via worker.
            String deliveryStatus = job.getStatus();
            String msgId = null;
            boolean accepted = false;
            boolean pendingNotification = true;
            String code = TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG;

            if (emailService.isEmailDeliveryEnabled() && emailService.isConfigured()) {
                var processed = outboxWorker.processSingleJob(job.getId());
                if (processed.isPresent()) {
                    var p = processed.get();
                    deliveryStatus = p.getStatus();
                    msgId = p.getProviderMessageId();
                    accepted = TransactionalEmailService.STATUS_RELAY_ACCEPTED.equals(deliveryStatus)
                            || TransactionalEmailService.STATUS_API_ACCEPTED.equals(deliveryStatus)
                            || "DELIVERED".equals(deliveryStatus);
                    pendingNotification = !("DELIVERED".equals(deliveryStatus) || "BOUNCED".equals(deliveryStatus));
                    code = p.getLastErrorCode();
                }
            } else {
                enquiry.setEmailDeliveryStatus("PENDING");
                enquiry.setEmailDeliveryDetail("Enquiry saved. Email notification queued pending activation.");
                enquiry.setEmailNotificationPending(true);
                enquiry.setEmailNextRetryAt(now.plus(java.time.Duration.ofMinutes(5)));
                repository.save(enquiry);
                if (mongoAuthStore != null) {
                    mongoAuthStore.saveEnquiry(enquiry);
                }
            }

            // Optional customer enquiry acknowledgement (disabled by default to conserve MailApp daily quota)
            if (properties.isEmailSendEnquiryAck()) {
                TransactionalEmailService.RenderedEmail ack = emailService.buildEnquiryAcknowledgementEmail(
                        id, enquiry.getName(), enquiry.getEmail(), subject
                );
                com.trendvex.backend.model.EmailOutboxItem ackJob = outboxWorker.enqueue(
                        "enquiry-ack-" + id,
                        "ENQUIRY_ACK",
                        "ENQUIRY_ACK",
                        id,
                        ack.toEmail(),
                        ack.replyTo(),
                        ack.subject(),
                        ack.html(),
                        ack.text()
                );
                if (emailService.isEmailDeliveryEnabled() && emailService.isConfigured()) {
                    outboxWorker.processSingleJob(ackJob.getId());
                }
            }

            log.info("Stored enquiry id={} outbox_id={} email_status={} receiver={}", id, job.getId(), deliveryStatus, receiver);

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("success", true);
            res.put("saved", true);
            res.put("enquiry_id", id);
            res.put("outbox_id", job.getId());
            res.put("submitted_at", now.toString());
            res.put("email_accepted", accepted);
            // NEVER report RELAY_ACCEPTED or API_ACCEPTED as DELIVERED
            res.put("email_delivered", "DELIVERED".equals(deliveryStatus));
            res.put("email_delivery_status", deliveryStatus);
            res.put("email_notification_pending", pendingNotification);
            res.put("email_provider_message_id", msgId);
            res.put("email_retry_count", job.getAttempts());
            if (!"DELIVERED".equals(deliveryStatus)) {
                if (code != null) {
                    res.put("code", code);
                }
                res.put("internal_status_note", accepted
                        ? (TransactionalEmailService.STATUS_RELAY_ACCEPTED.equals(deliveryStatus)
                            ? "Accepted by Google Apps Script MailApp relay; inbox delivery not independently verified."
                            : "Accepted by Resend API; awaiting delivery webhook confirmation.")
                        : "Email notification is pending configuration or retry.");
            }
            res.put("message", "Your enquiry has been received successfully.");
            return res;
        }

        // Direct fallback for unit tests constructed without EmailOutboxWorkerService
        TransactionalEmailService.EmailDeliveryResult delivery = emailService.sendEnquiryNotification(
                id,
                enquiry.getName(),
                enquiry.getEmail(),
                enquiry.getCompany(),
                subject,
                enquiry.getMessage(),
                now
        );

        boolean pendingNotification = !delivery.delivered();
        Instant nextRetryAt = pendingNotification ? now.plus(java.time.Duration.ofMinutes(5)) : null;

        enquiry.setEmailDeliveryStatus(delivery.status());
        enquiry.setEmailDeliveryDetail(delivery.detail());
        enquiry.setEmailProviderMessageId(delivery.messageId());
        enquiry.setEmailNotificationPending(pendingNotification);
        enquiry.setEmailRetryCount(0);
        enquiry.setEmailNextRetryAt(nextRetryAt);
        repository.save(enquiry);
        if (mongoAuthStore != null) {
            mongoAuthStore.saveEnquiry(enquiry);
        }

        log.info("Stored enquiry id={} email_status={} pending_notification={} retry_count=0 receiver={}",
                id, delivery.status(), pendingNotification, receiver);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("saved", true);
        res.put("enquiry_id", id);
        res.put("submitted_at", now.toString());
        res.put("email_accepted", delivery.delivered());
        res.put("email_delivered", "DELIVERED".equals(delivery.status()));
        res.put("email_delivery_status", delivery.status());
        res.put("email_notification_pending", pendingNotification);
        res.put("email_retry_count", 0);
        if (nextRetryAt != null) {
            res.put("email_next_retry_at", nextRetryAt.toString());
        }
        if (!delivery.delivered() && delivery.failureCategory() != null) {
            res.put("code", TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG.equals(delivery.status())
                    ? TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG
                    : delivery.failureCategory());
            res.put("internal_status_note", "Email notification is pending configuration.");
        }
        res.put("message", "Your enquiry has been received successfully.");
        return res;
    }

    private void enforceRateLimit(String key) {
        long now = System.currentTimeMillis();
        Deque<Long> q = rateBuckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() > WINDOW_MS) {
                q.pollFirst();
            }
            if (q.size() >= MAX_ENQUIRIES_PER_10_MIN) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many enquiries submitted recently. Please wait a few minutes and try again.");
            }
            q.addLast(now);
        }
    }
}
