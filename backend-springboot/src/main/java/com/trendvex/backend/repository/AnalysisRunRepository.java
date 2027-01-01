package com.trendvex.backend.repository;

import com.trendvex.backend.model.AnalysisRun;

import java.util.List;
import java.util.Optional;

public interface AnalysisRunRepository {
    AnalysisRun save(AnalysisRun entity);
    Optional<AnalysisRun> findById(String id);
    List<AnalysisRun> findAll();
    void deleteAll();
    long count();
    List<AnalysisRun> findTop20ByOrderByStartedAtDesc();
    Optional<AnalysisRun> findFirstByOrderByStartedAtDesc();
    Optional<AnalysisRun> findFirstByPlatformOrderByStartedAtDesc(String platform);
}
