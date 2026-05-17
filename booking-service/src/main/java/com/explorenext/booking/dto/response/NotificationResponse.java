package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.NotificationType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class NotificationResponse {
    private UUID id;
    private NotificationType notificationType;
    private String title;
    private String body;
    private UUID referenceId;
    private boolean read;
    private Instant createdAt;
}
