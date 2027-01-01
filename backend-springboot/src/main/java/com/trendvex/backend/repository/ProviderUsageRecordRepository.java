package com.trendvex.backend.repository;

import com.trendvex.backend.model.ProviderUsageRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProviderUsageRecordRepository extends JpaRepository<ProviderUsageRecord, String> {
    List<ProviderUsageRecord> findTop50ByOrderByCreatedAtDesc();
}
