package com.explorenext.notification.dto.request;

import com.explorenext.notification.enums.NotificationCategory;
import com.explorenext.notification.enums.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class IngestNotificationRequest {
    @NotNull
    private UUID userId;

    @NotNull
    private NotificationCategory category;

    @NotNull
    private NotificationType type;

    @NotBlank
    private String title;

    private String body;
    private String referenceId;
    private String deepLink;

    @NotBlank
    private String idempotencyKey;

    @NotBlank
    private String sourceService;
}
