package com.trendvex.backend.repository;

import com.trendvex.backend.model.ResearchNote;

import java.util.List;

public interface ResearchNoteRepository {
    ResearchNote save(ResearchNote entity);
    List<ResearchNote> findAll();
    void deleteAll();
    long count();
    List<ResearchNote> findTop50ByOrderByRetrievedAtDesc();
}
