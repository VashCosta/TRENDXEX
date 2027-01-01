package com.trendvex.backend.repository;

import com.trendvex.backend.model.AuthOtpToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface AuthOtpTokenRepository extends JpaRepository<AuthOtpToken, String> {
    Optional<AuthOtpToken> findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(String email, String purpose);
    long countByEmailIgnoreCaseAndPurposeAndCreatedAtAfter(String email, String purpose, Instant since);
    long countByRequestIpAndCreatedAtAfter(String requestIp, Instant since);
}
