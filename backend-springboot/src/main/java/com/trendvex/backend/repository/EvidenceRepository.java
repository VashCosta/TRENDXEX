package com.trendvex.backend.repository;

import com.trendvex.backend.model.EvidenceRecord;

import java.util.List;
import java.util.Optional;

public interface EvidenceRepository {
    EvidenceRecord save(EvidenceRecord entity);
    List<EvidenceRecord> saveAll(Iterable<EvidenceRecord> entities);
    List<EvidenceRecord> findAll();
    void deleteAll();
    long count();
    List<EvidenceRecord> findByAnalysisRunIdOrderByEvidenceCodeAsc(String analysisRunId);
    List<EvidenceRecord> findTop100ByOrderByRetrievedAtDesc();
    Optional<EvidenceRecord> findFirstByEvidenceCodeOrderByRetrievedAtDesc(String evidenceCode);
    void deleteByAnalysisRunId(String analysisRunId);
}
