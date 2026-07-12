package com.explorenext.notification;

import com.explorenext.notification.dto.request.IngestNotificationRequest;
import com.explorenext.notification.enums.NotificationCategory;
import com.explorenext.notification.enums.NotificationType;
import com.explorenext.notification.push.ExpoPushClient;
import com.explorenext.notification.repository.NotificationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationIngestIdempotencyTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired NotificationRepository notificationRepository;
    @MockBean ExpoPushClient expoPushClient;

    @Test
    void duplicateIdempotencyKey_returnsExisting() throws Exception {
        UUID userId = UUID.randomUUID();
        String key = "idem-" + UUID.randomUUID();

        IngestNotificationRequest req = new IngestNotificationRequest();
        req.setUserId(userId);
        req.setCategory(NotificationCategory.BOOKING);
        req.setType(NotificationType.BOOKING_CONFIRMED);
        req.setTitle("Booked");
        req.setBody("Your booking is confirmed");
        req.setIdempotencyKey(key);
        req.setSourceService("booking-service");

        mockMvc.perform(post("/internal/v1/notifications")
                        .header("X-Internal-Service-Key", "test-internal-service-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("Booked"));

        mockMvc.perform(post("/internal/v1/notifications")
                        .header("X-Internal-Service-Key", "test-internal-service-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.title").value("Booked"));

        assertEquals(1, notificationRepository.findAll().stream()
                .filter(n -> key.equals(n.getIdempotencyKey()))
                .count());
    }
}
