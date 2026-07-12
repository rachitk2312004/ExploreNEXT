package com.explorenext.notification;

import com.explorenext.notification.entity.Notification;
import com.explorenext.notification.enums.DeliveryStatus;
import com.explorenext.notification.enums.NotificationCategory;
import com.explorenext.notification.enums.NotificationType;
import com.explorenext.notification.push.ExpoPushClient;
import com.explorenext.notification.repository.NotificationRepository;
import com.explorenext.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UnreadAndMarkReadTest {

    @Autowired MockMvc mockMvc;
    @Autowired NotificationRepository notificationRepository;
    @Autowired NotificationService notificationService;
    @MockBean ExpoPushClient expoPushClient;

    @Test
    void unreadCount_andMarkRead_andMarkAll() throws Exception {
        UUID userId = UUID.randomUUID();
        Notification a = notificationRepository.save(Notification.builder()
                .userId(userId)
                .category(NotificationCategory.PAYMENT)
                .notificationType(NotificationType.PAYMENT_SUCCESS)
                .title("A")
                .idempotencyKey("unread-a-" + UUID.randomUUID())
                .sourceService("test")
                .deliveryStatus(DeliveryStatus.SKIPPED)
                .build());
        Notification b = notificationRepository.save(Notification.builder()
                .userId(userId)
                .category(NotificationCategory.BOOKING)
                .notificationType(NotificationType.BOOKING_REMINDER)
                .title("B")
                .idempotencyKey("unread-b-" + UUID.randomUUID())
                .sourceService("test")
                .deliveryStatus(DeliveryStatus.SKIPPED)
                .build());

        String jwt = TestJwtFactory.tokenFor(userId);

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(2));

        mockMvc.perform(post("/api/v1/notifications/" + a.getId() + "/read")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.read").value(true));

        Map<String, Long> count = notificationService.unreadCount(userId);
        assertEquals(1L, count.get("count"));

        mockMvc.perform(post("/api/v1/notifications/read-all")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updated").value(1));

        assertEquals(0L, notificationService.unreadCount(userId).get("count"));
        assertTrue(notificationRepository.findById(b.getId()).orElseThrow().isRead());
    }
}
