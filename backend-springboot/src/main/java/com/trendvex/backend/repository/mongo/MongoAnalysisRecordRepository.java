package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.AnalysisRecord;
import com.trendvex.backend.repository.AnalysisRecordRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoAnalysisRecordRepository extends AbstractMongoRepository<AnalysisRecord> implements AnalysisRecordRepository {

    public MongoAnalysisRecordRepository(MongoOperations mongoOps) {
        super(mongoOps, AnalysisRecord.class);
    }

    @Override
    public List<AnalysisRecord> findAllByOrderByCreatedAtDesc(Pageable pageable) {
        return findPaged(new Query().with(Sort.by(Sort.Direction.DESC, "createdAt")), pageable);
    }

    @Override
    public List<AnalysisRecord> findByOwnerUserIdOrderByCreatedAtDesc(String ownerUserId, Pageable pageable) {
        return findPaged(
                Query.query(Criteria.where("ownerUserId").is(ownerUserId)).with(Sort.by(Sort.Direction.DESC, "createdAt")),
                pageable
        );
    }
}
