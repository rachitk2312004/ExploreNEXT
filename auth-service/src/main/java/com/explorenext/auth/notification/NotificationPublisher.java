package com.explorenext.auth.notification;

import com.explorenext.auth.notification.outbox.NotificationOutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Enqueues notifications into the transactional outbox (sync, in-TX).
 * Delivery to notification-service is handled by {@link com.explorenext.auth.notification.outbox.NotificationOutboxRelay}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationPublisher {

    private static final String SOURCE_SERVICE = "auth-service";

    private final NotificationOutboxService outboxService;

    public void publish(
            UUID userId,
            String category,
            String type,
            String title,
            String body,
            String referenceId,
            String idempotencyKey) {
        outboxService.enqueue(
                userId,
                category,
                type,
                title,
                body,
                referenceId,
                null,
                idempotencyKey,
                SOURCE_SERVICE);
        log.debug("Enqueued notification userId={} type={} key={}", userId, type, idempotencyKey);
    }
}
