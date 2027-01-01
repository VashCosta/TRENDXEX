package com.trendvex.backend.repository;

import com.trendvex.backend.model.AuthOtpToken;

import java.time.Instant;
import java.util.Optional;

public interface AuthOtpTokenRepository {
    AuthOtpToken save(AuthOtpToken entity);
    Optional<AuthOtpToken> findById(String id);
    void deleteAll();
    long count();
    Optional<AuthOtpToken> findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(String email, String purpose);
    long countByEmailIgnoreCaseAndPurposeAndCreatedAtAfter(String email, String purpose, Instant since);
    long countByRequestIpAndCreatedAtAfter(String requestIp, Instant since);

    /**
     * Atomically consumes an active, unexpired OTP exactly once using MongoDB findAndModify.
     * Prevents simultaneous verification requests from consuming the same OTP twice.
     */
    Optional<AuthOtpToken> consumeValidOtpAtomically(String id, String purpose, Instant now);

    /**
     * Atomically increments failed attempt counter and marks consumed if maxAttempts is reached.
     */
    Optional<AuthOtpToken> incrementAttemptsAtomically(String id, String purpose, int maxAttempts, Instant now);
}
