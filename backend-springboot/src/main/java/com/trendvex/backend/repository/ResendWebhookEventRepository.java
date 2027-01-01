package com.trendvex.backend.repository;

import com.trendvex.backend.model.ResendWebhookEvent;

public interface ResendWebhookEventRepository {
    ResendWebhookEvent save(ResendWebhookEvent entity);
    boolean existsById(String svixId);
    void deleteAll();
    long count();

    /**
     * Atomically inserts the webhook event if svixId has not been seen yet.
     * Returns true if inserted, false if duplicate.
     */
    boolean insertIfAbsent(ResendWebhookEvent event);
}
