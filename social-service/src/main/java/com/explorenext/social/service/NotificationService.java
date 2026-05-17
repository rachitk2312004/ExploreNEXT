package com.explorenext.social.service;

import com.explorenext.social.document.Notification;
import com.explorenext.social.dto.response.CursorPageResponse;
import com.explorenext.social.dto.response.NotificationResponse;
import com.explorenext.social.enums.NotificationType;
import com.explorenext.social.exception.SocialException;
import com.explorenext.social.repository.mongo.NotificationRepository;
import com.explorenext.social.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final SocialMapper mapper;
    private final SimpMessagingTemplate messagingTemplate;

    public Notification create(UUID userId, NotificationType type, String title, String body, String referenceId) {
        Notification n = Notification.builder()
                .userId(userId)
                .type(type)
                .title(title)
                .body(body)
                .referenceId(referenceId)
                .read(false)
                .createdAt(Instant.now())
                .build();
        Notification saved = notificationRepository.save(n);
        pushWebSocket(userId, saved);
        return saved;
    }

    private void pushWebSocket(UUID userId, Notification notification) {
        messagingTemplate.convertAndSend("/topic/notifications/" + userId,
                mapper.toNotification(notification));
    }

    public CursorPageResponse<NotificationResponse> list(UUID userId, int size) {
        var items = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, size));
        var responses = items.stream().map(mapper::toNotification).toList();
        return CursorPageResponse.<NotificationResponse>builder()
                .content(responses)
                .size(responses.size())
                .hasMore(items.size() >= size)
                .build();
    }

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

    public long unreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }
}
