package com.explorenext.notification;

import com.explorenext.notification.entity.DeviceToken;
import com.explorenext.notification.entity.Notification;
import com.explorenext.notification.enums.DeliveryStatus;
import com.explorenext.notification.enums.NotificationCategory;
import com.explorenext.notification.enums.NotificationType;
import com.explorenext.notification.push.ExpoPushClient;
import com.explorenext.notification.repository.DeviceTokenRepository;
import com.explorenext.notification.repository.NotificationRepository;
import com.explorenext.notification.service.PushDeliveryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class ExpoPushDeliveryTest {

    @Autowired PushDeliveryService pushDeliveryService;
    @Autowired NotificationRepository notificationRepository;
    @Autowired DeviceTokenRepository deviceTokenRepository;
    @MockBean ExpoPushClient expoPushClient;

    @Test
    void invalidToken_softDeletesDevice_andMarksSentIfAnyOk() {
        UUID userId = UUID.randomUUID();
        DeviceToken bad = deviceTokenRepository.save(DeviceToken.builder()
                .userId(userId)
                .platform("IOS")
                .deviceId("bad-device")
                .expoPushToken("ExponentPushToken[bad]")
                .lastSeenAt(Instant.now())
                .build());
        DeviceToken good = deviceTokenRepository.save(DeviceToken.builder()
                .userId(userId)
                .platform("ANDROID")
                .deviceId("good-device")
                .expoPushToken("ExponentPushToken[good]")
                .lastSeenAt(Instant.now())
                .build());

        Notification n = notificationRepository.save(Notification.builder()
                .userId(userId)
                .category(NotificationCategory.BOOKING)
                .notificationType(NotificationType.BOOKING_CONFIRMED)
                .title("Hi")
                .body("body")
                .idempotencyKey("push-" + UUID.randomUUID())
                .sourceService("test")
                .deliveryStatus(DeliveryStatus.PENDING)
                .build());

        when(expoPushClient.send(anyList())).thenAnswer(invocation -> {
            List<ExpoPushClient.ExpoMessage> messages = invocation.getArgument(0);
            return messages.stream().map(m -> {
                ExpoPushClient.ExpoTicket ticket = new ExpoPushClient.ExpoTicket();
                if (m.to().contains("bad")) {
                    ticket.status = "error";
                    ticket.message = "Device not registered";
                    ticket.details = new ExpoPushClient.ExpoDetails();
                    ticket.details.error = "DeviceNotRegistered";
                } else {
                    ticket.status = "ok";
                }
                return ticket;
            }).toList();
        });

        pushDeliveryService.deliverOne(n.getId());

        Notification updated = notificationRepository.findById(n.getId()).orElseThrow();
        assertEquals(DeliveryStatus.SENT, updated.getDeliveryStatus());
        assertEquals(1, updated.getPushAttempts());

        assertTrue(deviceTokenRepository.findById(bad.getId()).orElseThrow().isDeleted());
        assertFalse(deviceTokenRepository.findById(good.getId()).orElseThrow().isDeleted());
    }

    @Test
    void allTicketsFail_staysPendingUntilMaxAttempts() {
        UUID userId = UUID.randomUUID();
        deviceTokenRepository.save(DeviceToken.builder()
                .userId(userId)
                .platform("IOS")
                .deviceId("only")
                .expoPushToken("ExponentPushToken[only]")
                .lastSeenAt(Instant.now())
                .build());

        Notification n = notificationRepository.save(Notification.builder()
                .userId(userId)
                .category(NotificationCategory.SYSTEM)
                .notificationType(NotificationType.SYSTEM)
                .title("Retry")
                .idempotencyKey("retry-" + UUID.randomUUID())
                .sourceService("test")
                .deliveryStatus(DeliveryStatus.PENDING)
                .build());

        ExpoPushClient.ExpoTicket fail = new ExpoPushClient.ExpoTicket();
        fail.status = "error";
        fail.message = "Temporary";
        fail.details = new ExpoPushClient.ExpoDetails();
        fail.details.error = "MessageTooBig";

        when(expoPushClient.send(anyList())).thenReturn(List.of(fail));

        pushDeliveryService.deliverOne(n.getId());
        Notification after1 = notificationRepository.findById(n.getId()).orElseThrow();
        assertEquals(DeliveryStatus.PENDING, after1.getDeliveryStatus());
        assertEquals(1, after1.getPushAttempts());
    }
}
