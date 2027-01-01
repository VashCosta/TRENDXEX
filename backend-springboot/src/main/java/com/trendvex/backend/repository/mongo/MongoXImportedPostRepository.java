package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.XImportedPost;
import com.trendvex.backend.repository.XImportedPostRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.regex.Pattern;

@Repository
public class MongoXImportedPostRepository extends AbstractMongoRepository<XImportedPost> implements XImportedPostRepository {

    public MongoXImportedPostRepository(MongoOperations mongoOps) {
        super(mongoOps, XImportedPost.class);
    }

    @Override
    public List<XImportedPost> findAllByOrderByRetrievedAtDesc() {
        return findAll(Sort.by(Sort.Direction.DESC, "retrievedAt"));
    }

    @Override
    public List<XImportedPost> findByAccountHandleIgnoreCaseOrderByRetrievedAtDesc(String handle) {
        if (handle == null || handle.isBlank()) return List.of();
        String quoted = "^" + Pattern.quote(handle.trim()) + "$";
        return mongoOps.find(
                Query.query(Criteria.where("accountHandle").regex(quoted, "i"))
                        .with(Sort.by(Sort.Direction.DESC, "retrievedAt")),
                XImportedPost.class
        );
    }

    @Override
    public List<XImportedPost> findByCompetitorTrueOrderByRetrievedAtDesc() {
        return mongoOps.find(
                Query.query(Criteria.where("competitor").is(true))
                        .with(Sort.by(Sort.Direction.DESC, "retrievedAt")),
                XImportedPost.class
        );
    }
}
