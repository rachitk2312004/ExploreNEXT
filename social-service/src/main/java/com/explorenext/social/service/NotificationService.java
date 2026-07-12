package com.explorenext.social.service;

import com.explorenext.social.document.Notification;
import com.explorenext.social.dto.response.CursorPageResponse;
import com.explorenext.social.dto.response.NotificationResponse;
import com.explorenext.social.enums.NotificationType;
import com.explorenext.social.exception.SocialException;
import com.explorenext.social.notification.NotificationPublisher;
import com.explorenext.social.repository.mongo.NotificationRepository;
import com.explorenext.social.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Social notification fan-out.
 * <p>
 * New events are pushed over WebSocket and enqueued to the durable notification-service
 * outbox; they are <strong>not</strong> written to Mongo. {@link #list}, {@link #markRead},
 * and {@link #unreadCount} still read Mongo for historical compatibility only — the
 * durable inbox for new notifications lives in notification-service.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final SocialMapper mapper;
    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationPublisher notificationPublisher;

    @Transactional
    public Notification create(UUID userId, NotificationType type, String title, String body, String referenceId) {
        String category = NotificationPublisher.mapCategory(type);
        String remoteType = NotificationPublisher.mapRemoteType(type);
        String refPart = referenceId != null && !referenceId.isBlank()
                ? referenceId
                : "none:" + Instant.now().getEpochSecond();
        String idempotencyKey = "social:" + remoteType + ":" + refPart + ":" + userId;

        Notification ephemeral = Notification.builder()
                .id(idempotencyKey)
                .userId(userId)
                .type(type)
                .title(title)
                .body(body)
                .referenceId(referenceId)
                .read(false)
                .createdAt(Instant.now())
                .build();

        pushWebSocket(userId, ephemeral);

        notificationPublisher.publish(
                userId,
                category,
                remoteType,
                title,
                body,
                referenceId,
                idempotencyKey);

        return ephemeral;
    }

    private void pushWebSocket(UUID userId, Notification notification) {
        messagingTemplate.convertAndSend("/topic/notifications/" + userId,
                mapper.toNotification(notification));
    }

    /** Legacy Mongo read path — historical notifications only. */
    public CursorPageResponse<NotificationResponse> list(UUID userId, int size) {
        var items = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, size));
        var responses = items.stream().map(mapper::toNotification).toList();
        return CursorPageResponse.<NotificationResponse>builder()
                .content(responses)
                .size(responses.size())
                .hasMore(items.size() >= size)
                .build();
    }

    /** Legacy Mongo read path — historical notifications only. */
    public void markRead(String notificationId) {
        UUID userId = SecurityUtils.currentUserId();
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new SocialException("Notification not found", HttpStatus.NOT_FOUND));
        if (!n.getUserId().equals(userId)) {
            throw new SocialException("Not authorized", HttpStatus.FORBIDDEN);
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    /** Legacy Mongo read path — historical notifications only. */
    public long unreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }
}
