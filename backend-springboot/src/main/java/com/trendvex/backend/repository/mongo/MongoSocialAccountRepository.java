package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.SocialAccount;
import com.trendvex.backend.repository.SocialAccountRepository;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.stereotype.Repository;

@Repository
public class MongoSocialAccountRepository extends AbstractMongoRepository<SocialAccount> implements SocialAccountRepository {
    public MongoSocialAccountRepository(MongoOperations mongoOps) {
        super(mongoOps, SocialAccount.class);
    }
}
