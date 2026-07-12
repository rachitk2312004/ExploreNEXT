package com.explorenext.notification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "device_tokens", indexes = {
        @Index(name = "idx_device_tokens_user", columnList = "user_id")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uq_device_tokens_user_device", columnNames = {"user_id", "device_id"})
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeviceToken extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 20)
    private String platform;

    @Column(name = "device_id", nullable = false, length = 128)
    private String deviceId;

    @Column(name = "expo_push_token", nullable = false, length = 512)
    private String expoPushToken;

    @Column(name = "app_version", length = 32)
    private String appVersion;

    @Column(length = 64)
    private String timezone;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;
}
