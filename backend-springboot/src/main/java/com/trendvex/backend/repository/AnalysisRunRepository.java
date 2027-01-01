package com.trendvex.backend.repository;

import com.trendvex.backend.model.AnalysisRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnalysisRunRepository extends JpaRepository<AnalysisRun, String> {
    List<AnalysisRun> findTop20ByOrderByStartedAtDesc();
    Optional<AnalysisRun> findFirstByOrderByStartedAtDesc();
    Optional<AnalysisRun> findFirstByPlatformOrderByStartedAtDesc(String platform);
}
