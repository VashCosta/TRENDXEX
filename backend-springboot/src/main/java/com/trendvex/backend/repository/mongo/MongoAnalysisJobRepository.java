package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.AnalysisJob;
import com.trendvex.backend.repository.AnalysisJobRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoAnalysisJobRepository extends AbstractMongoRepository<AnalysisJob> implements AnalysisJobRepository {

    public MongoAnalysisJobRepository(MongoOperations mongoOps) {
        super(mongoOps, AnalysisJob.class);
    }

    @Override
    public List<AnalysisJob> findTop15ByOrderByStartedAtDesc() {
        return findLimited(new Query().with(Sort.by(Sort.Direction.DESC, "startedAt")), 15);
    }
}
