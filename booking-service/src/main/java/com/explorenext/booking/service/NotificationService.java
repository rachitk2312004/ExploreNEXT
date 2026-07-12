package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.NotificationResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.Notification;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PartnerSettings;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.notification.NotificationPublisher;
import com.explorenext.booking.repository.NotificationRepository;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.repository.PartnerSettingsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Enqueues notifications via the transactional outbox.
 * Local {@code notifications} table is historical read-only (see {@link com.explorenext.booking.controller.NotificationController}).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final BookingMapper mapper;
    private final NotificationPublisher notificationPublisher;
    private final PartnerRepository partnerRepository;
    private final PartnerSettingsRepository partnerSettingsRepository;

    @Transactional
    public Notification notify(UUID userId, NotificationType type, String title, String body, UUID referenceId) {
        if (!shouldNotifyPartner(userId, type)) {
            log.debug("Skipping partner notification userId={} type={} due to preference", userId, type);
            return null;
        }

        Notification n = Notification.builder()
                .userId(userId)
                .notificationType(type)
                .title(title)
                .body(body)
                .referenceId(referenceId)
                .build();

        String category = NotificationPublisher.mapCategory(type);
        String refPart = referenceId != null ? referenceId.toString() : "none:" + Instant.now().getEpochSecond();
        String idempotencyKey = "booking:" + type.name() + ":" + userId + ":" + refPart;
        notificationPublisher.publish(
                userId,
                category,
                type.name(),
                title,
                body,
                referenceId != null ? referenceId.toString() : null,
                idempotencyKey);

        return n;
    }

    public void notifyPartner(UUID userId, NotificationType type, String title, String body, UUID referenceId) {
        notify(userId, type, title, body, referenceId);
    }

    /**
     * Partner optional categories respect PartnerSettings; missing settings default to allow.
     * PARTNER_* lifecycle and PAYMENT_/REFUND_ prefixes are always delivered.
     */
    boolean shouldNotifyPartner(UUID partnerUserId, NotificationType type) {
        if (type == null || partnerUserId == null) {
            return true;
        }
        String name = type.name();
        if (name.startsWith("PARTNER_")) {
            return true;
        }
        if (name.startsWith("PAYMENT_") || name.startsWith("REFUND_")) {
            return true;
        }

        boolean bookingPref = type == NotificationType.NEW_BOOKING
                || type == NotificationType.BOOKING_CANCELLED
                || type == NotificationType.BOOKING_REMINDER
                || type == NotificationType.LOW_INVENTORY;
        boolean reviewPref = type == NotificationType.REVIEW_RECEIVED
                || type == NotificationType.REVIEW_UPDATED;
        boolean payoutPref = name.startsWith("WITHDRAWAL_");

        if (!bookingPref && !reviewPref && !payoutPref) {
            return true;
        }

        return partnerRepository.findByUserIdAndDeletedFalse(partnerUserId)
                .map(Partner::getId)
                .flatMap(partnerSettingsRepository::findByPartnerIdAndDeletedFalse)
                .map(settings -> evaluatePreference(settings, bookingPref, reviewPref, payoutPref))
                .orElse(true);
    }

    private static boolean evaluatePreference(
            PartnerSettings settings,
            boolean bookingPref,
            boolean reviewPref,
            boolean payoutPref) {
        if (bookingPref) {
            return settings.isNotifyBookings();
        }
        if (reviewPref) {
            return settings.isNotifyReviews();
        }
        if (payoutPref) {
            return settings.isNotifyPayouts();
        }
        return true;
    }

    /** Historical local inbox only — new writes go to notification-service via outbox. */
    public PageResponse<NotificationResponse> list(UUID userId, int page, int size) {
        var result = notificationRepository.findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId,
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return PageResponse.from(result.map(mapper::toNotification));
    }

    public long unreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndReadFalseAndDeletedFalse(userId);
    }

    @Transactional
    public void markRead(UUID notificationId, UUID userId) {
        Notification n = notificationRepository.findById(notificationId)
                .filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Notification not found", HttpStatus.NOT_FOUND));
        if (!n.getUserId().equals(userId)) {
            throw new BookingException("Not authorized", HttpStatus.FORBIDDEN);
        }
        n.setRead(true);
        n.setReadAt(Instant.now());
        notificationRepository.save(n);
    }
}
