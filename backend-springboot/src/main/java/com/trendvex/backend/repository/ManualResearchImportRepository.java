package com.trendvex.backend.repository;

import com.trendvex.backend.model.ManualResearchImport;

import java.util.List;

public interface ManualResearchImportRepository {
    ManualResearchImport save(ManualResearchImport entity);
    List<ManualResearchImport> findAll();
    void deleteAll();
    long count();
    List<ManualResearchImport> findAllByOrderByImportedAtDesc();
}
