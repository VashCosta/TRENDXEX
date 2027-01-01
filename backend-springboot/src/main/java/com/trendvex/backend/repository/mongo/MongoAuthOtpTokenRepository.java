package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.AuthOtpToken;
import com.trendvex.backend.repository.AuthOtpTokenRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Repository
public class MongoAuthOtpTokenRepository implements AuthOtpTokenRepository {

    public static final String COLLECTION_AUTH_OTPS = "auth_otps";
    public static final String COLLECTION_PASSWORD_RESETS = "password_resets";

    private final MongoOperations mongoOps;

    public MongoAuthOtpTokenRepository(MongoOperations mongoOps) {
        this.mongoOps = mongoOps;
    }

    private String collectionForPurpose(String purpose) {
        return "PASSWORD_RESET".equalsIgnoreCase(purpose)
                ? COLLECTION_PASSWORD_RESETS
                : COLLECTION_AUTH_OTPS;
    }

    @Override
    public AuthOtpToken save(AuthOtpToken entity) {
        if (entity.getEmail() != null) {
            entity.setNormalizedEmail(entity.getEmail().trim().toLowerCase(Locale.ROOT));
        }
        return mongoOps.save(entity, collectionForPurpose(entity.getPurpose()));
    }

    @Override
    public Optional<AuthOtpToken> findById(String id) {
        if (id == null) return Optional.empty();
        AuthOtpToken auth = mongoOps.findById(id, AuthOtpToken.class, COLLECTION_AUTH_OTPS);
        if (auth != null) return Optional.of(auth);
        return Optional.ofNullable(mongoOps.findById(id, AuthOtpToken.class, COLLECTION_PASSWORD_RESETS));
    }

    @Override
    public void deleteAll() {
        mongoOps.remove(new Query(), COLLECTION_AUTH_OTPS);
        mongoOps.remove(new Query(), COLLECTION_PASSWORD_RESETS);
    }

    @Override
    public long count() {
        return mongoOps.count(new Query(), COLLECTION_AUTH_OTPS)
                + mongoOps.count(new Query(), COLLECTION_PASSWORD_RESETS);
    }

    @Override
    public Optional<AuthOtpToken> findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
            String email, String purpose) {
        if (email == null || purpose == null) return Optional.empty();
        String norm = email.trim().toLowerCase(Locale.ROOT);
        Query q = Query.query(Criteria.where("normalizedEmail").is(norm)
                        .and("purpose").is(purpose)
                        .and("consumedAt").is(null))
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .limit(1);
        return Optional.ofNullable(mongoOps.findOne(q, AuthOtpToken.class, collectionForPurpose(purpose)));
    }

    @Override
    public long countByEmailIgnoreCaseAndPurposeAndCreatedAtAfter(String email, String purpose, Instant since) {
        if (email == null || purpose == null) return 0;
        String norm = email.trim().toLowerCase(Locale.ROOT);
        Query q = Query.query(Criteria.where("normalizedEmail").is(norm)
                .and("purpose").is(purpose)
                .and("createdAt").gt(since));
        return mongoOps.count(q, AuthOtpToken.class, collectionForPurpose(purpose));
    }

    @Override
    public long countByRequestIpAndCreatedAtAfter(String requestIp, Instant since) {
        if (requestIp == null || requestIp.isBlank()) return 0;
        Query q = Query.query(Criteria.where("requestIp").is(requestIp).and("createdAt").gt(since));
        return mongoOps.count(q, AuthOtpToken.class, COLLECTION_AUTH_OTPS)
                + mongoOps.count(q, AuthOtpToken.class, COLLECTION_PASSWORD_RESETS);
    }

    @Override
    public Optional<AuthOtpToken> consumeValidOtpAtomically(String id, String purpose, Instant now) {
        if (id == null) return Optional.empty();
        String col = collectionForPurpose(purpose);
        Query q = Query.query(Criteria.where("_id").is(id)
                .and("consumedAt").is(null)
                .and("expiresAt").gt(now));
        AuthOtpToken updated = mongoOps.findAndModify(
                q,
                new Update().set("consumedAt", now),
                FindAndModifyOptions.options().returnNew(true),
                AuthOtpToken.class,
                col
        );
        return Optional.ofNullable(updated);
    }

    @Override
    public Optional<AuthOtpToken> incrementAttemptsAtomically(String id, String purpose, int maxAttempts, Instant now) {
        if (id == null) return Optional.empty();
        String col = collectionForPurpose(purpose);
        Query q = Query.query(Criteria.where("_id").is(id).and("consumedAt").is(null));
        AuthOtpToken updated = mongoOps.findAndModify(
                q,
                new Update().inc("attempts", 1),
                FindAndModifyOptions.options().returnNew(true),
                AuthOtpToken.class,
                col
        );
        if (updated != null && updated.getAttempts() >= maxAttempts && updated.getUsedAt() == null) {
            Query closeQ = Query.query(Criteria.where("_id").is(id).and("consumedAt").is(null));
            AuthOtpToken closed = mongoOps.findAndModify(
                    closeQ,
                    new Update().set("consumedAt", now),
                    FindAndModifyOptions.options().returnNew(true),
                    AuthOtpToken.class,
                    col
            );
            return Optional.ofNullable(closed != null ? closed : updated);
        }
        return Optional.ofNullable(updated);
    }
}
