package com.trendvex.backend.repository;

import com.trendvex.backend.model.SocialAccount;

import java.util.List;
import java.util.Optional;

public interface SocialAccountRepository {
    SocialAccount save(SocialAccount entity);
    Optional<SocialAccount> findById(String platform);
    List<SocialAccount> findAll();
    void deleteAll();
    long count();
}
