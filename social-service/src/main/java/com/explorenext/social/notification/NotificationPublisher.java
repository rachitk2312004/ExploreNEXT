package com.explorenext.social.notification;

import com.explorenext.social.enums.NotificationType;
import com.explorenext.social.notification.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Enqueues notifications into the transactional outbox (sync, same TX as caller).
 * Delivery to notification-service is handled by {@link com.explorenext.social.notification.outbox.OutboxRelay}.
 */
@Component
@RequiredArgsConstructor
public class NotificationPublisher {

    private static final String SOURCE_SERVICE = "social-service";

    private final OutboxService outboxService;

    public static String mapCategory(NotificationType type) {
        if (type == null) {
            return "SYSTEM";
        }
        return switch (type) {
            case LIKE, COMMENT, REPLY, SHARE -> "SOCIAL";
            case REVIEW_APPROVED, REVIEW_REJECTED, MODERATION -> "PLATFORM";
            case SYSTEM -> "SYSTEM";
        };
    }

    /** Maps social-local types onto notification-service NotificationType names. */
    public static String mapRemoteType(NotificationType type) {
        if (type == null) {
            return "SYSTEM";
        }
        return switch (type) {
            case LIKE, COMMENT, REPLY, SHARE, SYSTEM -> type.name();
            case REVIEW_APPROVED, REVIEW_REJECTED -> "REVIEW_UPDATED";
            case MODERATION -> "MODERATION_UPDATE";
        };
    }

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
