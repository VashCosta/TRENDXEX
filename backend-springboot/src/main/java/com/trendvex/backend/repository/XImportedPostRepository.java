package com.trendvex.backend.repository;

import com.trendvex.backend.model.XImportedPost;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface XImportedPostRepository extends JpaRepository<XImportedPost, String> {
    List<XImportedPost> findAllByOrderByRetrievedAtDesc();
    List<XImportedPost> findByAccountHandleIgnoreCaseOrderByRetrievedAtDesc(String handle);
    List<XImportedPost> findByCompetitorTrueOrderByRetrievedAtDesc();
}
