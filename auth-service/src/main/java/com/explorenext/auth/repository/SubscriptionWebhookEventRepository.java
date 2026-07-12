package com.explorenext.auth.repository;

import com.explorenext.auth.entity.SubscriptionWebhookEvent;
import com.explorenext.auth.enums.WebhookProcessingState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SubscriptionWebhookEventRepository extends JpaRepository<SubscriptionWebhookEvent, UUID> {

    Optional<SubscriptionWebhookEvent> findByEventIdAndDeletedFalse(String eventId);

    boolean existsByEventIdAndDeletedFalse(String eventId);

    /**
     * Atomically claim a webhook event for processing (handles retries after FAILED).
     */
    @Modifying
    @Query("""
            UPDATE SubscriptionWebhookEvent e
            SET e.processingState = com.explorenext.auth.enums.WebhookProcessingState.PROCESSING,
                e.processingError = null
            WHERE e.eventId = :eventId
              AND e.deleted = false
              AND e.processingState IN (
                  com.explorenext.auth.enums.WebhookProcessingState.RECEIVED,
                  com.explorenext.auth.enums.WebhookProcessingState.FAILED)
            """)
    int claimForProcessing(@Param("eventId") String eventId);
}
