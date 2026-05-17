package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.NotificationResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.Notification;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final BookingMapper mapper;

    @Transactional
    public Notification notify(UUID userId, NotificationType type, String title, String body, UUID referenceId) {
        Notification n = Notification.builder()
                .userId(userId)
                .notificationType(type)
                .title(title)
                .body(body)
                .referenceId(referenceId)
                .build();
        return notificationRepository.save(n);
    }

    public void notifyPartner(UUID userId, NotificationType type, String title, String body, UUID referenceId) {
        notify(userId, type, title, body, referenceId);
    }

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
