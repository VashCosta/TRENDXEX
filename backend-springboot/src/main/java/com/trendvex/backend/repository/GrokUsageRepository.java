package com.trendvex.backend.repository;

import com.trendvex.backend.model.GrokUsageLog;

import java.util.List;

public interface GrokUsageRepository {
    GrokUsageLog save(GrokUsageLog entity);
    List<GrokUsageLog> findAll();
    void deleteAll();
    long count();
    List<GrokUsageLog> findTop30ByOrderByCreatedAtDesc();
}
