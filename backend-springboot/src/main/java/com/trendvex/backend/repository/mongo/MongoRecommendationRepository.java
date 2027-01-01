package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.Recommendation;
import com.trendvex.backend.repository.RecommendationRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoRecommendationRepository extends AbstractMongoRepository<Recommendation> implements RecommendationRepository {

    public MongoRecommendationRepository(MongoOperations mongoOps) {
        super(mongoOps, Recommendation.class);
    }

    @Override
    public List<Recommendation> findByAnalysisRunIdOrderByPriorityScoreDesc(String analysisRunId) {
        return mongoOps.find(
                Query.query(Criteria.where("analysisRunId").is(analysisRunId)).with(Sort.by(Sort.Direction.DESC, "priorityScore")),
                Recommendation.class
        );
    }

    @Override
    public List<Recommendation> findTop50ByOrderByCreatedAtDesc() {
        return findLimited(new Query().with(Sort.by(Sort.Direction.DESC, "createdAt")), 50);
    }

    @Override
    public List<Recommendation> findByProblemCategory(String problemCategory) {
        return mongoOps.find(Query.query(Criteria.where("problemCategory").is(problemCategory)), Recommendation.class);
    }

    @Override
    public void deleteByAnalysisRunId(String analysisRunId) {
        mongoOps.remove(Query.query(Criteria.where("analysisRunId").is(analysisRunId)), Recommendation.class);
    }
}
