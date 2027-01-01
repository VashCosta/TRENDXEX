package com.trendvex.backend.repository;

import com.trendvex.backend.model.EmailDeliveryAttempt;

import java.util.List;

public interface EmailDeliveryAttemptRepository {
    EmailDeliveryAttempt save(EmailDeliveryAttempt entity);
    List<EmailDeliveryAttempt> findAll();
    void deleteAll();
    long count();
    List<EmailDeliveryAttempt> findTop50ByOrderByCreatedAtDesc();
    List<EmailDeliveryAttempt> findByRequestIdOrderByCreatedAtDesc(String requestId);
}
