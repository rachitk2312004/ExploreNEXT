package com.explorenext.booking.notification.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Enqueues notification rows inside the caller's transaction.
 * Must not perform HTTP — relay delivers asynchronously.
 */
@Service
@RequiredArgsConstructor
public class NotificationOutboxService {

    private final NotificationOutboxRepository repository;

    @Transactional
    public NotificationOutboxEvent enqueue(
            UUID userId,
            String category,
            String notificationType,
            String title,
            String body,
            String referenceId,
            String deepLink,
            String idempotencyKey,
            String sourceService) {
        return repository.findByIdempotencyKey(idempotencyKey).orElseGet(() -> {
            Instant now = Instant.now();
            NotificationOutboxEvent event = NotificationOutboxEvent.builder()
                    .userId(userId)
                    .category(category)
                    .notificationType(notificationType)
                    .title(title)
                    .body(body)
                    .referenceId(referenceId)
                    .deepLink(deepLink)
                    .idempotencyKey(idempotencyKey)
                    .sourceService(sourceService)
                    .status(OutboxStatus.PENDING)
                    .attempts(0)
                    .nextAttemptAt(now)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
            try {
                return repository.save(event);
            } catch (DataIntegrityViolationException ex) {
                return repository.findByIdempotencyKey(idempotencyKey)
                        .orElseThrow(() -> ex);
            }
        });
    }
}
