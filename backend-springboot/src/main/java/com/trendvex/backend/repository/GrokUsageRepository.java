package com.trendvex.backend.repository;

import com.trendvex.backend.model.GrokUsageLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GrokUsageRepository extends JpaRepository<GrokUsageLog, String> {
    List<GrokUsageLog> findTop30ByOrderByCreatedAtDesc();
}
