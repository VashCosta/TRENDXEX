package com.trendvex.backend.repository.mongo;

import com.mongodb.client.result.UpdateResult;
import com.trendvex.backend.model.UserSession;
import com.trendvex.backend.repository.UserSessionRepository;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoUserSessionRepository extends AbstractMongoRepository<UserSession> implements UserSessionRepository {

    public MongoUserSessionRepository(MongoOperations mongoOps) {
        super(mongoOps, UserSession.class);
    }

    @Override
    public List<UserSession> findByUserIdAndRevokedFalse(String userId) {
        if (userId == null) return List.of();
        return mongoOps.find(
                Query.query(Criteria.where("userId").is(userId).and("revoked").is(false)),
                UserSession.class
        );
    }

    @Override
    public int revokeAllForUser(String userId) {
        if (userId == null) return 0;
        UpdateResult res = mongoOps.updateMulti(
                Query.query(Criteria.where("userId").is(userId).and("revoked").is(false)),
                new Update().set("revoked", true),
                UserSession.class
        );
        return (int) res.getModifiedCount();
    }
}
