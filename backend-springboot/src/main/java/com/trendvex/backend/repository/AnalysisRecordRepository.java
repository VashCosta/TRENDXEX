package com.trendvex.backend.repository;

import com.trendvex.backend.model.AnalysisRecord;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnalysisRecordRepository extends JpaRepository<AnalysisRecord, String> {
    List<AnalysisRecord> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<AnalysisRecord> findByOwnerUserIdOrderByCreatedAtDesc(String ownerUserId, Pageable pageable);
}
