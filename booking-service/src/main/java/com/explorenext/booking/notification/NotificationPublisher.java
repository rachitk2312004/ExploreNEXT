package com.explorenext.booking.notification;

import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.notification.outbox.NotificationOutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Enqueues notifications into the transactional outbox (sync, in-TX).
 * Delivery to notification-service is handled by {@link com.explorenext.booking.notification.outbox.NotificationOutboxRelay}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationPublisher {

    private static final String SOURCE_SERVICE = "booking-service";

    private final NotificationOutboxService outboxService;

    public static String mapCategory(NotificationType type) {
        if (type == null) {
            return "SYSTEM";
        }
        String name = type.name();
        if (name.startsWith("BOOKING_") || type == NotificationType.NEW_BOOKING || type == NotificationType.BOOKING_REMINDER) {
            return "BOOKING";
        }
        if (name.startsWith("PAYMENT_") || name.startsWith("REFUND_")) {
            return "PAYMENT";
        }
        if (name.startsWith("PARTNER_")) {
            return "PARTNER";
        }
        if (type == NotificationType.SYSTEM) {
            return "SYSTEM";
        }
        // MODERATION_*, LISTING_*, DOCUMENT_*, REVIEW_*, LOW_INVENTORY, HOTEL_*,
        // INVOICE_*, SETTLEMENT_*, WITHDRAWAL_*, NEW_MESSAGE → PLATFORM
        return "PLATFORM";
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
        log.debug("Enqueued notification userId={} type={} key={}", userId, type, idempotencyKey);
    }
}
