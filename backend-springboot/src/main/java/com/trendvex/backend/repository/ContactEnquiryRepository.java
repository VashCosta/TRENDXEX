package com.trendvex.backend.repository;

import com.trendvex.backend.model.ContactEnquiry;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

public interface ContactEnquiryRepository {
    ContactEnquiry save(ContactEnquiry entity);
    Optional<ContactEnquiry> findById(String id);
    List<ContactEnquiry> findAll();
    List<ContactEnquiry> findAll(Sort sort);
    void deleteAll();
    long count();
}
