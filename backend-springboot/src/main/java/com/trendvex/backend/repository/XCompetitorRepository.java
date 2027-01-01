package com.trendvex.backend.repository;

import com.trendvex.backend.model.XCompetitor;

import java.util.List;
import java.util.Optional;

public interface XCompetitorRepository {
    XCompetitor save(XCompetitor entity);
    Optional<XCompetitor> findById(String handle);
    void deleteById(String handle);
    List<XCompetitor> findAll();
    void deleteAll();
    long count();
    List<XCompetitor> findAllByOrderByAddedAtDesc();
}
