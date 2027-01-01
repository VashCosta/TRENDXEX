package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.EvidenceRecord;
import com.trendvex.backend.repository.EvidenceRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MongoEvidenceRepository extends AbstractMongoRepository<EvidenceRecord> implements EvidenceRepository {

    public MongoEvidenceRepository(MongoOperations mongoOps) {
        super(mongoOps, EvidenceRecord.class);
    }

    @Override
    public List<EvidenceRecord> findByAnalysisRunIdOrderByEvidenceCodeAsc(String analysisRunId) {
        return mongoOps.find(
                Query.query(Criteria.where("analysisRunId").is(analysisRunId)).with(Sort.by(Sort.Direction.ASC, "evidenceCode")),
                EvidenceRecord.class
        );
    }

    @Override
    public List<EvidenceRecord> findTop100ByOrderByRetrievedAtDesc() {
        return findLimited(new Query().with(Sort.by(Sort.Direction.DESC, "retrievedAt")), 100);
    }

    @Override
    public Optional<EvidenceRecord> findFirstByEvidenceCodeOrderByRetrievedAtDesc(String evidenceCode) {
        return findOne(Query.query(Criteria.where("evidenceCode").is(evidenceCode))
                .with(Sort.by(Sort.Direction.DESC, "retrievedAt"))
                .limit(1));
    }

    @Override
    public void deleteByAnalysisRunId(String analysisRunId) {
        mongoOps.remove(Query.query(Criteria.where("analysisRunId").is(analysisRunId)), EvidenceRecord.class);
    }
}
