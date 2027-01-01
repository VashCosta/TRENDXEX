package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.AnalysisRun;
import com.trendvex.backend.repository.AnalysisRunRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MongoAnalysisRunRepository extends AbstractMongoRepository<AnalysisRun> implements AnalysisRunRepository {

    public MongoAnalysisRunRepository(MongoOperations mongoOps) {
        super(mongoOps, AnalysisRun.class);
    }

    @Override
    public List<AnalysisRun> findTop20ByOrderByStartedAtDesc() {
        return findLimited(new Query().with(Sort.by(Sort.Direction.DESC, "startedAt")), 20);
    }

    @Override
    public Optional<AnalysisRun> findFirstByOrderByStartedAtDesc() {
        return findOne(new Query().with(Sort.by(Sort.Direction.DESC, "startedAt")).limit(1));
    }

    @Override
    public Optional<AnalysisRun> findFirstByPlatformOrderByStartedAtDesc(String platform) {
        return findOne(Query.query(Criteria.where("platform").is(platform))
                .with(Sort.by(Sort.Direction.DESC, "startedAt"))
                .limit(1));
    }
}
