package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.MetricSnapshot;
import com.trendvex.backend.repository.MetricSnapshotRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoMetricSnapshotRepository extends AbstractMongoRepository<MetricSnapshot> implements MetricSnapshotRepository {

    public MongoMetricSnapshotRepository(MongoOperations mongoOps) {
        super(mongoOps, MetricSnapshot.class);
    }

    @Override
    public List<MetricSnapshot> findByPlatformOrderByCapturedAtDesc(String platform) {
        return mongoOps.find(
                Query.query(Criteria.where("platform").is(platform)).with(Sort.by(Sort.Direction.DESC, "capturedAt")),
                MetricSnapshot.class
        );
    }

    @Override
    public List<MetricSnapshot> findByContentIdOrderByCapturedAtDesc(String contentId) {
        return mongoOps.find(
                Query.query(Criteria.where("contentId").is(contentId)).with(Sort.by(Sort.Direction.DESC, "capturedAt")),
                MetricSnapshot.class
        );
    }

    @Override
    public List<MetricSnapshot> findTop50ByOrderByCapturedAtDesc() {
        return findLimited(new Query().with(Sort.by(Sort.Direction.DESC, "capturedAt")), 50);
    }
}
