package com.explorenext.notification.service;

import com.explorenext.notification.dto.request.IngestNotificationRequest;
import com.explorenext.notification.dto.response.NotificationResponse;
import com.explorenext.notification.dto.response.PageResponse;
import com.explorenext.notification.entity.Notification;
import com.explorenext.notification.entity.NotificationPreference;
import com.explorenext.notification.enums.DeliveryStatus;
import com.explorenext.notification.exception.NotificationException;
import com.explorenext.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final PreferenceService preferenceService;
    private final PushDeliveryService pushDeliveryService;

    @Transactional
    public Optional<NotificationResponse> ingest(IngestNotificationRequest req) {
        Optional<Notification> existing = notificationRepository.findByIdempotencyKey(req.getIdempotencyKey());
        if (existing.isPresent()) {
            return Optional.of(toResponse(existing.get()));
        }

        NotificationPreference prefs = preferenceService.getOrCreate(req.getUserId());
        if (!preferenceService.shouldPersistInApp(req.getCategory(), prefs)) {
            return Optional.empty();
        }

        boolean sendPush = preferenceService.shouldSendPush(req.getCategory(), prefs);
        Notification notification = Notification.builder()
                .userId(req.getUserId())
                .category(req.getCategory())
                .notificationType(req.getType())
                .title(req.getTitle())
                .body(req.getBody())
                .referenceId(req.getReferenceId())
                .deepLink(req.getDeepLink())
                .idempotencyKey(req.getIdempotencyKey())
                .sourceService(req.getSourceService())
                .deliveryStatus(sendPush ? DeliveryStatus.PENDING : DeliveryStatus.SKIPPED)
                .build();
        try {
            notification = notificationRepository.saveAndFlush(notification);
        } catch (org.springframework.dao.DataIntegrityViolationException dup) {
            return notificationRepository.findByIdempotencyKey(req.getIdempotencyKey()).map(this::toResponse);
        }
        final UUID notificationId = notification.getId();

        if (sendPush) {
            if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
                org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                        new org.springframework.transaction.support.TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                pushDeliveryService.enqueue(notificationId);
                            }
                        });
            } else {
                pushDeliveryService.enqueue(notificationId);
            }
        }
        return Optional.of(toResponse(notification));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(UUID userId, int page, int size) {
        var result = notificationRepository
                .findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, PageRequest.of(page, size))
                .map(this::toResponse);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public Map<String, Long> unreadCount(UUID userId) {
        return Map.of("count", notificationRepository.countByUserIdAndReadFalseAndDeletedFalse(userId));
    }

    @Transactional
    public NotificationResponse markRead(UUID userId, UUID notificationId) {
        Notification n = notificationRepository.findByIdAndDeletedFalse(notificationId)
                .orElseThrow(() -> new NotificationException("Notification not found", HttpStatus.NOT_FOUND, "NOT_FOUND"));
        if (!n.getUserId().equals(userId)) {
            throw new NotificationException("Forbidden", HttpStatus.FORBIDDEN, "FORBIDDEN");
        }
        if (!n.isRead()) {
            n.setRead(true);
            n.setReadAt(Instant.now());
            n = notificationRepository.save(n);
        }
        return toResponse(n);
    }

    @Transactional
    public Map<String, Integer> markAllRead(UUID userId) {
        int updated = notificationRepository.markAllRead(userId, Instant.now());
        return Map.of("updated", updated);
    }

    public NotificationResponse toResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .userId(n.getUserId())
                .category(n.getCategory())
                .type(n.getNotificationType())
                .title(n.getTitle())
                .body(n.getBody())
                .referenceId(n.getReferenceId())
                .deepLink(n.getDeepLink())
                .read(n.isRead())
                .readAt(n.getReadAt())
                .deliveryStatus(n.getDeliveryStatus())
                .sourceService(n.getSourceService())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
