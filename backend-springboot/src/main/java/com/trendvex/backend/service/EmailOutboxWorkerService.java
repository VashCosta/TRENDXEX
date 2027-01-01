package com.trendvex.backend.service;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.model.ContactEnquiry;
import com.trendvex.backend.model.EmailOutboxItem;
import com.trendvex.backend.repository.ContactEnquiryRepository;
import com.trendvex.backend.repository.EmailOutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistent Email Outbox & Background Delivery Worker.
 * - Saves every notification job before any network call.
 * - Sends via configured EmailProvider (Google Apps Script MailApp relay or Resend) with idempotencyKey.
 * - Never marks RELAY_ACCEPTED or API_ACCEPTED as DELIVERED.
 * - Applies bounded retries with exponential backoff, transitioning to DEAD_LETTER on exhaustion.
 * - Supports safe manual retry by admins.
 */
@Service
public class EmailOutboxWorkerService {

    private static final Logger log = LoggerFactory.getLogger(EmailOutboxWorkerService.class);
    private static final List<String> POLLABLE_STATUSES = List.of(
            EmailOutboxItem.STATUS_PENDING,
            EmailOutboxItem.STATUS_FAILED
    );
    private static final long[] BACKOFF_SECONDS = {30L, 120L, 600L, 1800L, 3600L};

    private final EmailOutboxRepository outboxRepo;
    private final ContactEnquiryRepository enquiryRepo;
    private final TransactionalEmailService emailService;
    private final MongoAuthStoreService mongoAuthStore;
    private final TrendvexProperties properties;

    public EmailOutboxWorkerService(
            EmailOutboxRepository outboxRepo,
            ContactEnquiryRepository enquiryRepo,
            TransactionalEmailService emailService,
            MongoAuthStoreService mongoAuthStore,
            TrendvexProperties properties
    ) {
        this.outboxRepo = outboxRepo;
        this.enquiryRepo = enquiryRepo;
        this.emailService = emailService;
        this.mongoAuthStore = mongoAuthStore;
        this.properties = properties;
    }

    @Transactional
    public EmailOutboxItem enqueue(
            String idempotencyKey,
            String jobType,
            String relatedEntityType,
            String relatedEntityId,
            String recipientEmail,
            String replyToEmail,
            String subject,
            String htmlBody,
            String textBody
    ) {
        Optional<EmailOutboxItem> existing = outboxRepo.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }
        Instant now = Instant.now();
        EmailOutboxItem item = new EmailOutboxItem();
        item.setId(UUID.randomUUID().toString());
        item.setIdempotencyKey(idempotencyKey);
        item.setJobType(jobType);
        item.setRelatedEntityType(relatedEntityType);
        item.setRelatedEntityId(relatedEntityId);
        item.setRecipientEmail(recipientEmail);
        item.setReplyToEmail(replyToEmail);
        item.setSubject(subject);
        item.setHtmlBody(htmlBody);
        item.setTextBody(textBody);
        item.setStatus(EmailOutboxItem.STATUS_PENDING);
        item.setAttempts(0);
        item.setMaxAttempts(5);
        item.setNextAttemptAt(now);
        item.setCreatedAt(now);
        item.setUpdatedAt(now);
        outboxRepo.save(item);
        if (mongoAuthStore != null) {
            mongoAuthStore.saveOutboxItem(item);
        }
        return item;
    }

    @Scheduled(fixedDelay = 15_000L, initialDelay = 10_000L)
    public void scheduledDrain() {
        if (!properties.isOutboxWorkerEnabled() || !properties.isEmailDeliveryEnabled()) {
            return;
        }
        drainDueJobs();
    }

    public int drainDueJobs() {
        List<EmailOutboxItem> due = outboxRepo
                .findTop20ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(POLLABLE_STATUSES, Instant.now());
        int processed = 0;
        for (EmailOutboxItem item : due) {
            processSingleJob(item.getId());
            processed++;
        }
        return processed;
    }

    public Optional<EmailOutboxItem> processSingleJob(String outboxId) {
        Optional<EmailOutboxItem> opt = outboxRepo.findById(outboxId);
        if (opt.isEmpty()) return Optional.empty();
        EmailOutboxItem item = opt.get();
        if (EmailOutboxItem.STATUS_DELIVERED.equals(item.getStatus())
                || EmailOutboxItem.STATUS_RELAY_ACCEPTED.equals(item.getStatus())
                || EmailOutboxItem.STATUS_API_ACCEPTED.equals(item.getStatus())
                || EmailOutboxItem.STATUS_BOUNCED.equals(item.getStatus())
                || EmailOutboxItem.STATUS_DEAD_LETTER.equals(item.getStatus())) {
            return Optional.of(item);
        }

        Instant now = Instant.now();
        item.setStatus(EmailOutboxItem.STATUS_PROCESSING);
        item.setAttempts(item.getAttempts() + 1);
        item.setLastAttemptAt(now);
        item.setUpdatedAt(now);
        outboxRepo.save(item);

        TransactionalEmailService.EmailDeliveryResult res = emailService.sendOutboxMessage(
                item.getId(),
                item.getIdempotencyKey(),
                item.getJobType(),
                item.getRecipientEmail(),
                item.getReplyToEmail(),
                item.getSubject(),
                item.getHtmlBody(),
                item.getTextBody()
        );

        item.setLastHttpStatus(res.httpStatus());
        if (res.delivered()) {
            // IMPORTANT: Relay/API acceptance is RELAY_ACCEPTED or API_ACCEPTED — NEVER DELIVERED.
            String acceptedStatus = (res.status() != null && !res.status().isBlank())
                    ? res.status()
                    : emailService.activeProvider().acceptedStatus();
            item.setStatus(acceptedStatus);
            item.setProviderMessageId(res.messageId());
            item.setApiAcceptedAt(Instant.now());
            item.setLastErrorCode(null);
            item.setLastErrorMessage(null);
            item.setNextAttemptAt(null);
        } else {
            item.setLastErrorCode(res.failureCategory());
            item.setLastErrorMessage(res.detail());
            boolean exhausted = item.getAttempts() >= item.getMaxAttempts();
            if (exhausted) {
                item.setStatus(EmailOutboxItem.STATUS_DEAD_LETTER);
                item.setNextAttemptAt(null);
                log.error("Outbox job moved to DEAD_LETTER id={} jobType={} attempts={} errorCode={}",
                        item.getId(), item.getJobType(), item.getAttempts(), res.failureCategory());
            } else {
                long delaySec = BACKOFF_SECONDS[Math.min(item.getAttempts() - 1, BACKOFF_SECONDS.length - 1)];
                item.setStatus(EmailOutboxItem.STATUS_FAILED);
                item.setNextAttemptAt(Instant.now().plus(Duration.ofSeconds(delaySec)));
            }
        }
        item.setUpdatedAt(Instant.now());
        outboxRepo.save(item);
        if (mongoAuthStore != null) {
            mongoAuthStore.saveOutboxItem(item);
        }
        syncRelatedEnquiry(item);
        return Optional.of(item);
    }

    public Optional<EmailOutboxItem> manualRetryForEnquiry(String enquiryId) {
        List<EmailOutboxItem> items = outboxRepo
                .findByRelatedEntityTypeAndRelatedEntityIdOrderByCreatedAtDesc("ENQUIRY", enquiryId);
        if (items.isEmpty()) {
            return Optional.empty();
        }
        EmailOutboxItem latest = items.get(0);
        if (EmailOutboxItem.STATUS_DELIVERED.equals(latest.getStatus())) {
            return Optional.of(latest);
        }
        // Reset status & allow bounded fresh retry safely
        latest.setStatus(EmailOutboxItem.STATUS_PENDING);
        latest.setNextAttemptAt(Instant.now());
        if (latest.getAttempts() >= latest.getMaxAttempts()) {
            latest.setMaxAttempts(latest.getAttempts() + 1);
        }
        latest.setUpdatedAt(Instant.now());
        outboxRepo.save(latest);
        if (mongoAuthStore != null) {
            mongoAuthStore.saveOutboxItem(latest);
        }
        return processSingleJob(latest.getId());
    }

    public void syncRelatedEnquiry(EmailOutboxItem item) {
        if (!"ENQUIRY".equals(item.getRelatedEntityType()) || item.getRelatedEntityId() == null) {
            return;
        }
        enquiryRepo.findById(item.getRelatedEntityId()).ifPresent(enq -> {
            enq.setEmailDeliveryStatus(item.getStatus());
            String acceptedNote = EmailOutboxItem.STATUS_RELAY_ACCEPTED.equals(item.getStatus())
                    ? "Accepted by Google Apps Script MailApp relay; inbox delivery not independently verified."
                    : (EmailOutboxItem.STATUS_API_ACCEPTED.equals(item.getStatus())
                        ? "Accepted by Resend API; awaiting delivery webhook."
                        : null);
            enq.setEmailDeliveryDetail(item.getLastErrorMessage() != null ? item.getLastErrorMessage() : acceptedNote);
            enq.setEmailProviderMessageId(item.getProviderMessageId());
            enq.setEmailRetryCount(item.getAttempts());
            enq.setEmailNextRetryAt(item.getNextAttemptAt());
            boolean pending = EmailOutboxItem.STATUS_PENDING.equals(item.getStatus())
                    || EmailOutboxItem.STATUS_PROCESSING.equals(item.getStatus())
                    || EmailOutboxItem.STATUS_FAILED.equals(item.getStatus())
                    || EmailOutboxItem.STATUS_RELAY_ACCEPTED.equals(item.getStatus())
                    || EmailOutboxItem.STATUS_API_ACCEPTED.equals(item.getStatus());
            enq.setEmailNotificationPending(pending);
            enquiryRepo.save(enq);
            if (mongoAuthStore != null) {
                mongoAuthStore.saveEnquiry(enq);
            }
        });
    }
}
