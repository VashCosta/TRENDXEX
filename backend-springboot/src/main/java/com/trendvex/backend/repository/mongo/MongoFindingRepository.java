package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.PerformanceFinding;
import com.trendvex.backend.repository.FindingRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoFindingRepository extends AbstractMongoRepository<PerformanceFinding> implements FindingRepository {

    public MongoFindingRepository(MongoOperations mongoOps) {
        super(mongoOps, PerformanceFinding.class);
    }

    @Override
    public List<PerformanceFinding> findByAnalysisRunIdOrderByFindingCodeAsc(String analysisRunId) {
        return mongoOps.find(
                Query.query(Criteria.where("analysisRunId").is(analysisRunId)).with(Sort.by(Sort.Direction.ASC, "findingCode")),
                PerformanceFinding.class
        );
    }

    @Override
    public List<PerformanceFinding> findTop50ByOrderByCreatedAtDesc() {
        return findLimited(new Query().with(Sort.by(Sort.Direction.DESC, "createdAt")), 50);
    }

    @Override
    public void deleteByAnalysisRunId(String analysisRunId) {
        mongoOps.remove(Query.query(Criteria.where("analysisRunId").is(analysisRunId)), PerformanceFinding.class);
    }
}
