package com.trendvex.backend.repository;

import com.trendvex.backend.model.Experiment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExperimentRepository extends JpaRepository<Experiment, String> {
    List<Experiment> findAllByOrderByCreatedAtDesc();
    List<Experiment> findByProblemCategory(String problemCategory);
    List<Experiment> findByStatus(String status);
}
