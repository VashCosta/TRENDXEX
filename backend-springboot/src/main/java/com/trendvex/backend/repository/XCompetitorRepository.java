package com.trendvex.backend.repository;

import com.trendvex.backend.model.XCompetitor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface XCompetitorRepository extends JpaRepository<XCompetitor, String> {
    List<XCompetitor> findAllByOrderByAddedAtDesc();
}
