package com.trendvex.backend.repository;

import com.trendvex.backend.model.EmailOutboxItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EmailOutboxRepository extends JpaRepository<EmailOutboxItem, String> {
    Optional<EmailOutboxItem> findByIdempotencyKey(String idempotencyKey);
    Optional<EmailOutboxItem> findFirstByProviderMessageId(String providerMessageId);
    List<EmailOutboxItem> findByRelatedEntityTypeAndRelatedEntityIdOrderByCreatedAtDesc(String entityType, String entityId);
    List<EmailOutboxItem> findTop20ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(Collection<String> statuses, Instant now);
    List<EmailOutboxItem> findTop100ByOrderByCreatedAtDesc();
}
