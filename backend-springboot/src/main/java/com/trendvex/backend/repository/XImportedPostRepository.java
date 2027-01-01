package com.trendvex.backend.repository;

import com.trendvex.backend.model.XImportedPost;

import java.util.List;

public interface XImportedPostRepository {
    XImportedPost save(XImportedPost entity);
    boolean existsById(String postId);
    List<XImportedPost> findAll();
    void deleteAll();
    long count();
    List<XImportedPost> findAllByOrderByRetrievedAtDesc();
    List<XImportedPost> findByAccountHandleIgnoreCaseOrderByRetrievedAtDesc(String handle);
    List<XImportedPost> findByCompetitorTrueOrderByRetrievedAtDesc();
}
