package com.trendvex.backend.repository;

import com.trendvex.backend.model.EmailOutboxItem;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EmailOutboxRepository {
    EmailOutboxItem save(EmailOutboxItem entity);
    Optional<EmailOutboxItem> findById(String id);
    List<EmailOutboxItem> findAll();
    void deleteAll();
    long count();
    Optional<EmailOutboxItem> findByIdempotencyKey(String idempotencyKey);
    Optional<EmailOutboxItem> findFirstByProviderMessageId(String providerMessageId);
    List<EmailOutboxItem> findByRelatedEntityTypeAndRelatedEntityIdOrderByCreatedAtDesc(String entityType, String entityId);
    List<EmailOutboxItem> findTop20ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(Collection<String> statuses, Instant now);
    List<EmailOutboxItem> findTop100ByOrderByCreatedAtDesc();

    /**
     * Atomically transitions an eligible job to PROCESSING and increments attempts.
     * Prevents concurrent workers from claiming and double-sending the same email job.
     */
    Optional<EmailOutboxItem> claimForProcessing(String id, Collection<String> allowedStatuses, Instant now);
}
