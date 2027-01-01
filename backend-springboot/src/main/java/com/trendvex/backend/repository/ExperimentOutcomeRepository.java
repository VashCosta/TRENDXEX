package com.trendvex.backend.repository;

import com.trendvex.backend.model.ExperimentOutcome;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExperimentOutcomeRepository extends JpaRepository<ExperimentOutcome, String> {
    Optional<ExperimentOutcome> findFirstByExperimentIdOrderByRecordedAtDesc(String experimentId);
    List<ExperimentOutcome> findAllByOrderByRecordedAtDesc();
}
