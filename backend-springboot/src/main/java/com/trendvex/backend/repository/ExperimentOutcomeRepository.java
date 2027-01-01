package com.trendvex.backend.repository;

import com.trendvex.backend.model.ExperimentOutcome;

import java.util.List;
import java.util.Optional;

public interface ExperimentOutcomeRepository {
    ExperimentOutcome save(ExperimentOutcome entity);
    List<ExperimentOutcome> findAll();
    void deleteAll();
    long count();
    Optional<ExperimentOutcome> findFirstByExperimentIdOrderByRecordedAtDesc(String experimentId);
    List<ExperimentOutcome> findAllByOrderByRecordedAtDesc();
}
