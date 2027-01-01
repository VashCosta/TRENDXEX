package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.GrokUsageLog;
import com.trendvex.backend.repository.GrokUsageRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoGrokUsageRepository extends AbstractMongoRepository<GrokUsageLog> implements GrokUsageRepository {

    public MongoGrokUsageRepository(MongoOperations mongoOps) {
        super(mongoOps, GrokUsageLog.class);
    }

    @Override
    public List<GrokUsageLog> findTop30ByOrderByCreatedAtDesc() {
        return findLimited(new Query().with(Sort.by(Sort.Direction.DESC, "createdAt")), 30);
    }
}
