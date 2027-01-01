package com.trendvex.backend.repository;

import com.trendvex.backend.model.Experiment;

import java.util.List;
import java.util.Optional;

public interface ExperimentRepository {
    Experiment save(Experiment entity);
    Optional<Experiment> findById(String id);
    List<Experiment> findAll();
    void deleteAll();
    long count();
    List<Experiment> findAllByOrderByCreatedAtDesc();
    List<Experiment> findByProblemCategory(String problemCategory);
    List<Experiment> findByStatus(String status);
}
