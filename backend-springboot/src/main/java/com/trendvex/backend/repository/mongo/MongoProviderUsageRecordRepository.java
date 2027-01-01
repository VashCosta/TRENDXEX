package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.ProviderUsageRecord;
import com.trendvex.backend.repository.ProviderUsageRecordRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoProviderUsageRecordRepository extends AbstractMongoRepository<ProviderUsageRecord>
        implements ProviderUsageRecordRepository {

    public MongoProviderUsageRecordRepository(MongoOperations mongoOps) {
        super(mongoOps, ProviderUsageRecord.class);
    }

    @Override
    public List<ProviderUsageRecord> findTop50ByOrderByCreatedAtDesc() {
        return findLimited(new Query().with(Sort.by(Sort.Direction.DESC, "createdAt")), 50);
    }
}
