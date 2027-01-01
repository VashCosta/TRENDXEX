package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.EmailOutboxItem;
import com.trendvex.backend.repository.EmailOutboxRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class MongoEmailOutboxRepository extends AbstractMongoRepository<EmailOutboxItem> implements EmailOutboxRepository {

    public MongoEmailOutboxRepository(MongoOperations mongoOps) {
        super(mongoOps, EmailOutboxItem.class);
    }

    @Override
    public Optional<EmailOutboxItem> findByIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null) return Optional.empty();
        return findOne(Query.query(Criteria.where("idempotencyKey").is(idempotencyKey)));
    }

    @Override
    public Optional<EmailOutboxItem> findFirstByProviderMessageId(String providerMessageId) {
        if (providerMessageId == null) return Optional.empty();
        return findOne(Query.query(Criteria.where("providerMessageId").is(providerMessageId)).limit(1));
    }

    @Override
    public List<EmailOutboxItem> findByRelatedEntityTypeAndRelatedEntityIdOrderByCreatedAtDesc(String entityType, String entityId) {
        Query q = Query.query(Criteria.where("relatedEntityType").is(entityType).and("relatedEntityId").is(entityId))
                .with(Sort.by(Sort.Direction.DESC, "createdAt"));
        return mongoOps.find(q, EmailOutboxItem.class);
    }

    @Override
    public List<EmailOutboxItem> findTop20ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
            Collection<String> statuses, Instant now) {
        Query q = Query.query(Criteria.where("status").in(statuses).and("nextAttemptAt").lte(now))
                .with(Sort.by(Sort.Direction.ASC, "createdAt"));
        return findLimited(q, 20);
    }

    @Override
    public List<EmailOutboxItem> findTop100ByOrderByCreatedAtDesc() {
        return findLimited(new Query().with(Sort.by(Sort.Direction.DESC, "createdAt")), 100);
    }

    @Override
    public Optional<EmailOutboxItem> claimForProcessing(String id, Collection<String> allowedStatuses, Instant now) {
        if (id == null || allowedStatuses == null || allowedStatuses.isEmpty()) return Optional.empty();
        Query q = Query.query(Criteria.where("_id").is(id).and("status").in(allowedStatuses));
        Update u = new Update()
                .set("status", EmailOutboxItem.STATUS_PROCESSING)
                .inc("attempts", 1)
                .set("lastAttemptAt", now)
                .set("updatedAt", now);
        EmailOutboxItem claimed = mongoOps.findAndModify(
                q, u, FindAndModifyOptions.options().returnNew(true), EmailOutboxItem.class);
        return Optional.ofNullable(claimed);
    }
}
