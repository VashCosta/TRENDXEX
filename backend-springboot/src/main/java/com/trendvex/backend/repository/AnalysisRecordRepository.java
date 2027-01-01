package com.trendvex.backend.repository;

import com.trendvex.backend.model.AnalysisRecord;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface AnalysisRecordRepository {
    AnalysisRecord save(AnalysisRecord entity);
    Optional<AnalysisRecord> findById(String id);
    boolean existsById(String id);
    void deleteById(String id);
    List<AnalysisRecord> findAll();
    void deleteAll();
    long count();
    List<AnalysisRecord> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<AnalysisRecord> findByOwnerUserIdOrderByCreatedAtDesc(String ownerUserId, Pageable pageable);
}
