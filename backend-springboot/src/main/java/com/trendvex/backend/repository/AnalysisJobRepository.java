package com.trendvex.backend.repository;

import com.trendvex.backend.model.AnalysisJob;

import java.util.List;
import java.util.Optional;

public interface AnalysisJobRepository {
    AnalysisJob save(AnalysisJob entity);
    Optional<AnalysisJob> findById(String id);
    List<AnalysisJob> findAll();
    void deleteAll();
    long count();
    List<AnalysisJob> findTop15ByOrderByStartedAtDesc();
}
