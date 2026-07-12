package com.explorenext.trip.notification;

import com.explorenext.trip.notification.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Enqueues notifications into the transactional outbox (sync, same TX as caller).
 * Delivery to notification-service is handled by {@link com.explorenext.trip.notification.outbox.OutboxRelay}.
 */
@Component
@RequiredArgsConstructor
public class NotificationPublisher {

    private static final String SOURCE_SERVICE = "trip-service";

    private final OutboxService outboxService;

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
    }
}
