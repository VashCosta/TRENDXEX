package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.ExperimentOutcome;
import com.trendvex.backend.repository.ExperimentOutcomeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MongoExperimentOutcomeRepository extends AbstractMongoRepository<ExperimentOutcome>
        implements ExperimentOutcomeRepository {

    public MongoExperimentOutcomeRepository(MongoOperations mongoOps) {
        super(mongoOps, ExperimentOutcome.class);
    }

    @Override
    public Optional<ExperimentOutcome> findFirstByExperimentIdOrderByRecordedAtDesc(String experimentId) {
        return findOne(Query.query(Criteria.where("experimentId").is(experimentId))
                .with(Sort.by(Sort.Direction.DESC, "recordedAt"))
                .limit(1));
    }

    @Override
    public List<ExperimentOutcome> findAllByOrderByRecordedAtDesc() {
        return findAll(Sort.by(Sort.Direction.DESC, "recordedAt"));
    }
}
