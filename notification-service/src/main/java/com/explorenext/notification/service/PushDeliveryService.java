package com.explorenext.notification.service;

import com.explorenext.notification.config.AppProperties;
import com.explorenext.notification.entity.DeviceToken;
import com.explorenext.notification.entity.Notification;
import com.explorenext.notification.enums.DeliveryStatus;
import com.explorenext.notification.push.ExpoPushClient;
import com.explorenext.notification.repository.DeviceTokenRepository;
import com.explorenext.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PushDeliveryService {
    private final NotificationRepository notificationRepository;
    private final DeviceTokenRepository deviceTokenRepository;
    private final ExpoPushClient expoPushClient;
    private final AppProperties appProperties;
    private final DeviceTokenService deviceTokenService;

    @Async("notificationPushExecutor")
    public void enqueue(UUID notificationId) {
        deliverOne(notificationId);
    }

    @Scheduled(fixedDelayString = "${app.push.retry-interval-ms:60000}")
    public void retryPending() {
        if (!appProperties.getPush().isEnabled()) {
            return;
        }
        List<Notification> pending = notificationRepository.findPendingForPush(
                DeliveryStatus.PENDING,
                appProperties.getPush().getMaxAttempts(),
                PageRequest.of(0, 50));
        for (Notification n : pending) {
            deliverOne(n.getId());
        }
    }

    @Transactional
    public void deliverOne(UUID notificationId) {
        Notification notification = notificationRepository.findByIdAndDeletedFalse(notificationId).orElse(null);
        if (notification == null || notification.getDeliveryStatus() != DeliveryStatus.PENDING) {
            return;
        }

        if (!appProperties.getPush().isEnabled()) {
            notification.setDeliveryStatus(DeliveryStatus.SKIPPED);
            notificationRepository.save(notification);
            return;
        }

        if (notification.getPushAttempts() >= appProperties.getPush().getMaxAttempts()) {
            notification.setDeliveryStatus(DeliveryStatus.FAILED);
            notification.setLastPushError("Max push attempts exceeded");
            notificationRepository.save(notification);
            return;
        }

        List<DeviceToken> tokens = deviceTokenRepository.findByUserIdAndDeletedFalse(notification.getUserId());
        if (tokens.isEmpty()) {
            notification.setDeliveryStatus(DeliveryStatus.SKIPPED);
            notification.setLastPushError("No active device tokens");
            notificationRepository.save(notification);
            return;
        }

        notification.setPushAttempts(notification.getPushAttempts() + 1);
        List<ExpoPushClient.ExpoMessage> messages = tokens.stream()
                .map(t -> new ExpoPushClient.ExpoMessage(
                        t.getExpoPushToken(),
                        notification.getTitle(),
                        notification.getBody(),
                        buildData(notification)))
                .toList();

        try {
            List<ExpoPushClient.ExpoTicket> tickets = expoPushClient.send(messages);
            boolean anyOk = false;
            StringBuilder errors = new StringBuilder();

            for (int i = 0; i < tickets.size(); i++) {
                ExpoPushClient.ExpoTicket ticket = tickets.get(i);
                if ("ok".equalsIgnoreCase(ticket.status)) {
                    anyOk = true;
                    continue;
                }
                String errorCode = ticket.details != null ? ticket.details.error : null;
                if ("DeviceNotRegistered".equalsIgnoreCase(errorCode)) {
                    deviceTokenService.softDeleteByExpoToken(messages.get(i).to());
                }
                if (errors.length() > 0) {
                    errors.append("; ");
                }
                errors.append(ticket.message != null ? ticket.message : String.valueOf(errorCode));
            }

            if (anyOk || tickets.isEmpty()) {
                notification.setDeliveryStatus(DeliveryStatus.SENT);
                notification.setLastPushError(null);
            } else if (notification.getPushAttempts() >= appProperties.getPush().getMaxAttempts()) {
                notification.setDeliveryStatus(DeliveryStatus.FAILED);
                notification.setLastPushError(errors.toString());
            } else {
                notification.setLastPushError(errors.toString());
            }
        } catch (Exception e) {
            notification.setLastPushError(e.getMessage());
            if (notification.getPushAttempts() >= appProperties.getPush().getMaxAttempts()) {
                notification.setDeliveryStatus(DeliveryStatus.FAILED);
            }
            log.warn("Push delivery failed for {}: {}", notificationId, e.getMessage());
        }
        notificationRepository.save(notification);
    }

    private Map<String, Object> buildData(Notification n) {
        Map<String, Object> data = new HashMap<>();
        data.put("notificationId", n.getId().toString());
        data.put("category", n.getCategory().name());
        data.put("type", n.getNotificationType().name());
        if (n.getReferenceId() != null) {
            data.put("referenceId", n.getReferenceId());
        }
        if (n.getDeepLink() != null) {
            data.put("deepLink", n.getDeepLink());
        }
        return data;
    }
}
