package com.explorenext.notification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "notification_preferences", uniqueConstraints = {
        @UniqueConstraint(name = "uq_notification_preferences_user", columnNames = "user_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationPreference extends BaseEntity {
    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "booking_updates", nullable = false)
    @Builder.Default
    private boolean bookingUpdates = true;

    @Column(name = "trip_reminders", nullable = false)
    @Builder.Default
    private boolean tripReminders = true;

    @Column(name = "social_activity", nullable = false)
    @Builder.Default
    private boolean socialActivity = true;

    @Column(nullable = false)
    @Builder.Default
    private boolean promotions = false;

    @Column(name = "push_enabled", nullable = false)
    @Builder.Default
    private boolean pushEnabled = true;

    @Column(name = "email_product", nullable = false)
    @Builder.Default
    private boolean emailProduct = true;
}
