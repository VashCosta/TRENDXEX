package com.trendvex.backend.repository;

import com.trendvex.backend.model.ManualResearchImport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ManualResearchImportRepository extends JpaRepository<ManualResearchImport, String> {
    List<ManualResearchImport> findAllByOrderByImportedAtDesc();
}
