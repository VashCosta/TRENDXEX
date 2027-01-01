package com.trendvex.backend.repository;

import com.trendvex.backend.model.PerformanceFinding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FindingRepository extends JpaRepository<PerformanceFinding, String> {
    List<PerformanceFinding> findByAnalysisRunIdOrderByFindingCodeAsc(String analysisRunId);
    List<PerformanceFinding> findTop50ByOrderByCreatedAtDesc();
}
