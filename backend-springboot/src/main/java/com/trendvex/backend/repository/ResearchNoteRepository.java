package com.trendvex.backend.repository;

import com.trendvex.backend.model.ResearchNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResearchNoteRepository extends JpaRepository<ResearchNote, String> {
    List<ResearchNote> findTop50ByOrderByRetrievedAtDesc();
}
