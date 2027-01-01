package com.trendvex.backend.repository;

import com.trendvex.backend.model.Recommendation;

import java.util.List;
import java.util.Optional;

public interface RecommendationRepository {
    Recommendation save(Recommendation entity);
    List<Recommendation> saveAll(Iterable<Recommendation> entities);
    Optional<Recommendation> findById(String id);
    List<Recommendation> findAll();
    void deleteAll();
    long count();
    List<Recommendation> findByAnalysisRunIdOrderByPriorityScoreDesc(String analysisRunId);
    List<Recommendation> findTop50ByOrderByCreatedAtDesc();
    List<Recommendation> findByProblemCategory(String problemCategory);
    void deleteByAnalysisRunId(String analysisRunId);
}
