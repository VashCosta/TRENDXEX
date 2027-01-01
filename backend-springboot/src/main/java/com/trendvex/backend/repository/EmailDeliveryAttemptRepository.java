package com.trendvex.backend.repository;

import com.trendvex.backend.model.EmailDeliveryAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmailDeliveryAttemptRepository extends JpaRepository<EmailDeliveryAttempt, String> {
    List<EmailDeliveryAttempt> findTop50ByOrderByCreatedAtDesc();
    List<EmailDeliveryAttempt> findByRequestIdOrderByCreatedAtDesc(String requestId);
}
