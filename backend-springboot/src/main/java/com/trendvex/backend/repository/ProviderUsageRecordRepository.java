package com.trendvex.backend.repository;

import com.trendvex.backend.model.ProviderUsageRecord;

import java.util.List;

public interface ProviderUsageRecordRepository {
    ProviderUsageRecord save(ProviderUsageRecord entity);
    List<ProviderUsageRecord> findAll();
    void deleteAll();
    long count();
    List<ProviderUsageRecord> findTop50ByOrderByCreatedAtDesc();
}
