package com.explorenext.notification;

import com.explorenext.notification.entity.Notification;
import com.explorenext.notification.enums.DeliveryStatus;
import com.explorenext.notification.enums.NotificationCategory;
import com.explorenext.notification.enums.NotificationType;
import com.explorenext.notification.exception.NotificationException;
import com.explorenext.notification.push.ExpoPushClient;
import com.explorenext.notification.repository.NotificationRepository;
import com.explorenext.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationOwnershipIdorTest {

    @Autowired MockMvc mockMvc;
    @Autowired NotificationRepository notificationRepository;
    @Autowired NotificationService notificationService;
    @MockBean ExpoPushClient expoPushClient;

    @Test
    void markRead_otherUsersNotification_returns403() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();

        Notification n = notificationRepository.save(Notification.builder()
                .userId(owner)
                .category(NotificationCategory.BOOKING)
                .notificationType(NotificationType.BOOKING_CONFIRMED)
                .title("Owned")
                .body("body")
                .idempotencyKey("idor-" + UUID.randomUUID())
                .sourceService("test")
                .deliveryStatus(DeliveryStatus.SKIPPED)
                .build());

        mockMvc.perform(post("/api/v1/notifications/" + n.getId() + "/read")
                        .header("Authorization", "Bearer " + TestJwtFactory.tokenFor(attacker)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errors.code").value("FORBIDDEN"));

        NotificationException ex = assertThrows(NotificationException.class,
                () -> notificationService.markRead(attacker, n.getId()));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}
