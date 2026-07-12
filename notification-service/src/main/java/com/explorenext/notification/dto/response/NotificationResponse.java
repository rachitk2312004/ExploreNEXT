package com.explorenext.notification.dto.response;

import com.explorenext.notification.enums.DeliveryStatus;
import com.explorenext.notification.enums.NotificationCategory;
import com.explorenext.notification.enums.NotificationType;
import com.fasterxml.jackson.annotation.JsonGetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private UUID id;
    private UUID userId;
    private NotificationCategory category;
    /** Canonical type field for new clients. */
    private NotificationType type;
    private String title;
    private String body;
    private String referenceId;
    private String deepLink;
    private boolean read;
    private Instant readAt;
    private DeliveryStatus deliveryStatus;
    private String sourceService;
    private Instant createdAt;

    /** Backward-compatible alias used by existing web/mobile clients. */
    @JsonGetter("notificationType")
    public NotificationType getNotificationType() {
        return type;
    }

    @JsonIgnore
    public void setNotificationType(NotificationType notificationType) {
        this.type = notificationType;
    }
}
