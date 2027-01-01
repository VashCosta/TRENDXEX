package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.EmailDeliveryAttempt;
import com.trendvex.backend.repository.EmailDeliveryAttemptRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoEmailDeliveryAttemptRepository extends AbstractMongoRepository<EmailDeliveryAttempt>
        implements EmailDeliveryAttemptRepository {

    public MongoEmailDeliveryAttemptRepository(MongoOperations mongoOps) {
        super(mongoOps, EmailDeliveryAttempt.class);
    }

    @Override
    public List<EmailDeliveryAttempt> findTop50ByOrderByCreatedAtDesc() {
        return findLimited(new Query().with(Sort.by(Sort.Direction.DESC, "createdAt")), 50);
    }

    @Override
    public List<EmailDeliveryAttempt> findByRequestIdOrderByCreatedAtDesc(String requestId) {
        return mongoOps.find(
                Query.query(Criteria.where("requestId").is(requestId)).with(Sort.by(Sort.Direction.DESC, "createdAt")),
                EmailDeliveryAttempt.class
        );
    }
}
