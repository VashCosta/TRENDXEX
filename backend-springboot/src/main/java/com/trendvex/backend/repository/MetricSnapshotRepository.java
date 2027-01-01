package com.trendvex.backend.repository;

import com.trendvex.backend.model.MetricSnapshot;

import java.util.List;

public interface MetricSnapshotRepository {
    MetricSnapshot save(MetricSnapshot entity);
    List<MetricSnapshot> findAll();
    void deleteAll();
    long count();
    List<MetricSnapshot> findByPlatformOrderByCapturedAtDesc(String platform);
    List<MetricSnapshot> findByContentIdOrderByCapturedAtDesc(String contentId);
    List<MetricSnapshot> findTop50ByOrderByCapturedAtDesc();
}
