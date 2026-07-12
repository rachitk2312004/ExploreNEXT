package com.explorenext.social.notification.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Enqueues notification events inside the caller's transaction for durable relay.
 */
@Service
@RequiredArgsConstructor
public class OutboxService {

    private final NotificationOutboxRepository repository;

    @Transactional
    public NotificationOutboxEvent enqueue(
            UUID userId,
            String category,
            String type,
            String title,
            String body,
            String referenceId,
            String deepLink,
            String idempotencyKey,
            String sourceService) {
        return repository.findByIdempotencyKey(idempotencyKey)
                .orElseGet(() -> insertNew(
                        userId, category, type, title, body, referenceId, deepLink, idempotencyKey, sourceService));
    }

    private NotificationOutboxEvent insertNew(
            UUID userId,
            String category,
            String type,
            String title,
            String body,
            String referenceId,
            String deepLink,
            String idempotencyKey,
            String sourceService) {
        Instant now = Instant.now();
        NotificationOutboxEvent event = NotificationOutboxEvent.builder()
                .userId(userId)
                .category(category)
                .notificationType(type)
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
    }
}
