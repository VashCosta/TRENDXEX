package com.trendvex.backend.repository;

import com.trendvex.backend.model.AppUser;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository {
    AppUser save(AppUser entity);
    Optional<AppUser> findById(String id);
    List<AppUser> findAll();
    void deleteAll();
    long count();
    Optional<AppUser> findByEmailIgnoreCase(String email);
    Optional<AppUser> findByGoogleSub(String googleSub);
    boolean existsByEmailIgnoreCase(String email);
}
