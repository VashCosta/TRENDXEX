package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.repository.AppUserRepository;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.Locale;
import java.util.Optional;

@Repository
public class MongoAppUserRepository extends AbstractMongoRepository<AppUser> implements AppUserRepository {

    public MongoAppUserRepository(MongoOperations mongoOps) {
        super(mongoOps, AppUser.class);
    }

    @Override
    public AppUser save(AppUser entity) {
        if (entity.getEmail() != null) {
            entity.setNormalizedEmail(entity.getEmail().trim().toLowerCase(Locale.ROOT));
        }
        return super.save(entity);
    }

    @Override
    public Optional<AppUser> findByEmailIgnoreCase(String email) {
        if (email == null || email.isBlank()) return Optional.empty();
        String norm = email.trim().toLowerCase(Locale.ROOT);
        return findOne(Query.query(Criteria.where("normalizedEmail").is(norm)));
    }

    @Override
    public Optional<AppUser> findByGoogleSub(String googleSub) {
        if (googleSub == null || googleSub.isBlank()) return Optional.empty();
        return findOne(Query.query(Criteria.where("googleSub").is(googleSub)));
    }

    @Override
    public boolean existsByEmailIgnoreCase(String email) {
        if (email == null || email.isBlank()) return false;
        String norm = email.trim().toLowerCase(Locale.ROOT);
        return mongoOps.exists(Query.query(Criteria.where("normalizedEmail").is(norm)), AppUser.class);
    }
}
