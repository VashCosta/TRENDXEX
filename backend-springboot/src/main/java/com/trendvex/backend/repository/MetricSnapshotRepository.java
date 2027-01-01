package com.trendvex.backend.repository;

import com.trendvex.backend.model.MetricSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MetricSnapshotRepository extends JpaRepository<MetricSnapshot, String> {
    List<MetricSnapshot> findByPlatformOrderByCapturedAtDesc(String platform);
    List<MetricSnapshot> findByContentIdOrderByCapturedAtDesc(String contentId);
    List<MetricSnapshot> findTop50ByOrderByCapturedAtDesc();
}
