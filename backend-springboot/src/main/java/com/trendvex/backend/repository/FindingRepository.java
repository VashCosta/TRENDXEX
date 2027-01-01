package com.trendvex.backend.repository;

import com.trendvex.backend.model.PerformanceFinding;

import java.util.List;

public interface FindingRepository {
    PerformanceFinding save(PerformanceFinding entity);
    List<PerformanceFinding> saveAll(Iterable<PerformanceFinding> entities);
    List<PerformanceFinding> findAll();
    void deleteAll();
    long count();
    List<PerformanceFinding> findByAnalysisRunIdOrderByFindingCodeAsc(String analysisRunId);
    List<PerformanceFinding> findTop50ByOrderByCreatedAtDesc();
    void deleteByAnalysisRunId(String analysisRunId);
}
