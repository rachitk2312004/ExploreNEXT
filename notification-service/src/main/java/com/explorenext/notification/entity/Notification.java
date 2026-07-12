package com.explorenext.notification.entity;

import com.explorenext.notification.enums.DeliveryStatus;
import com.explorenext.notification.enums.NotificationCategory;
import com.explorenext.notification.enums.NotificationType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notifications_user_created", columnList = "user_id, created_at")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uq_notifications_idempotency_key", columnNames = "idempotency_key")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private NotificationCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 64)
    private NotificationType notificationType;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String body;

    @Column(name = "reference_id", length = 128)
    private String referenceId;

    @Column(name = "deep_link", length = 512)
    private String deepLink;

    @Column(name = "read", nullable = false)
    @Builder.Default
    private boolean read = false;

    @Column(name = "read_at")
    private Instant readAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 32)
    @Builder.Default
    private DeliveryStatus deliveryStatus = DeliveryStatus.PENDING;

    @Column(name = "push_attempts", nullable = false)
    @Builder.Default
    private int pushAttempts = 0;

    @Column(name = "last_push_error", columnDefinition = "TEXT")
    private String lastPushError;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 255)
    private String idempotencyKey;

    @Column(name = "source_service", length = 64)
    private String sourceService;
}
