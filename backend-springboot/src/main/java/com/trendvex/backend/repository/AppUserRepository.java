package com.trendvex.backend.repository;

import com.trendvex.backend.model.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, String> {
    Optional<AppUser> findByEmailIgnoreCase(String email);
    Optional<AppUser> findByGoogleSub(String googleSub);
    boolean existsByEmailIgnoreCase(String email);
}
