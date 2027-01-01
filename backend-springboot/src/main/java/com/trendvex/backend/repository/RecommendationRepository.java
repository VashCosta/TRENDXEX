package com.trendvex.backend.repository;

import com.trendvex.backend.model.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecommendationRepository extends JpaRepository<Recommendation, String> {
    List<Recommendation> findByAnalysisRunIdOrderByPriorityScoreDesc(String analysisRunId);
    List<Recommendation> findTop50ByOrderByCreatedAtDesc();
    List<Recommendation> findByProblemCategory(String problemCategory);
}
