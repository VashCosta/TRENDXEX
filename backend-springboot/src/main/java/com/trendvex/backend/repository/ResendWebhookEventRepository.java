package com.trendvex.backend.repository;

import com.trendvex.backend.model.ResendWebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResendWebhookEventRepository extends JpaRepository<ResendWebhookEvent, String> {
}
