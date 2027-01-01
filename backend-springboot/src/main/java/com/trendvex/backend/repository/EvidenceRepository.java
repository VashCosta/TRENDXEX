package com.trendvex.backend.repository;

import com.trendvex.backend.model.EvidenceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EvidenceRepository extends JpaRepository<EvidenceRecord, String> {
    List<EvidenceRecord> findByAnalysisRunIdOrderByEvidenceCodeAsc(String analysisRunId);
    List<EvidenceRecord> findTop100ByOrderByRetrievedAtDesc();
    Optional<EvidenceRecord> findFirstByEvidenceCodeOrderByRetrievedAtDesc(String evidenceCode);
}
