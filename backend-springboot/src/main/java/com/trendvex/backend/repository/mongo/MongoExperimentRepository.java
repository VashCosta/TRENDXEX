package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.Experiment;
import com.trendvex.backend.repository.ExperimentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoExperimentRepository extends AbstractMongoRepository<Experiment> implements ExperimentRepository {

    public MongoExperimentRepository(MongoOperations mongoOps) {
        super(mongoOps, Experiment.class);
    }

    @Override
    public List<Experiment> findAllByOrderByCreatedAtDesc() {
        return findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @Override
    public List<Experiment> findByProblemCategory(String problemCategory) {
        return mongoOps.find(Query.query(Criteria.where("problemCategory").is(problemCategory)), Experiment.class);
    }

    @Override
    public List<Experiment> findByStatus(String status) {
        return mongoOps.find(Query.query(Criteria.where("status").is(status)), Experiment.class);
    }
}
