package com.trendvex.backend.repository;

import com.trendvex.backend.model.UserSession;

import java.util.List;
import java.util.Optional;

public interface UserSessionRepository {
    UserSession save(UserSession entity);
    Optional<UserSession> findById(String tokenHash);
    List<UserSession> findAll();
    void deleteAll();
    long count();
    List<UserSession> findByUserIdAndRevokedFalse(String userId);
    int revokeAllForUser(String userId);
}
