package com.trendvex.backend.repository;

import com.trendvex.backend.model.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface UserSessionRepository extends JpaRepository<UserSession, String> {
    List<UserSession> findByUserIdAndRevokedFalse(String userId);

    @Modifying
    @Transactional
    @Query("UPDATE UserSession s SET s.revoked = true WHERE s.userId = :userId AND s.revoked = false")
    int revokeAllForUser(@Param("userId") String userId);
}
