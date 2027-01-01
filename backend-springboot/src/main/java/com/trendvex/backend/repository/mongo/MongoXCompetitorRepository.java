package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.XCompetitor;
import com.trendvex.backend.repository.XCompetitorRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoXCompetitorRepository extends AbstractMongoRepository<XCompetitor> implements XCompetitorRepository {

    public MongoXCompetitorRepository(MongoOperations mongoOps) {
        super(mongoOps, XCompetitor.class);
    }

    @Override
    public List<XCompetitor> findAllByOrderByAddedAtDesc() {
        return findAll(Sort.by(Sort.Direction.DESC, "addedAt"));
    }
}
