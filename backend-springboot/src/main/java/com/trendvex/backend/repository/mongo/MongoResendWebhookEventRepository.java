package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.ResendWebhookEvent;
import com.trendvex.backend.repository.ResendWebhookEventRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.stereotype.Repository;

@Repository
public class MongoResendWebhookEventRepository extends AbstractMongoRepository<ResendWebhookEvent>
        implements ResendWebhookEventRepository {

    public MongoResendWebhookEventRepository(MongoOperations mongoOps) {
        super(mongoOps, ResendWebhookEvent.class);
    }

    @Override
    public boolean insertIfAbsent(ResendWebhookEvent event) {
        try {
            mongoOps.insert(event);
            return true;
        } catch (DuplicateKeyException dup) {
            return false;
        }
    }
}
