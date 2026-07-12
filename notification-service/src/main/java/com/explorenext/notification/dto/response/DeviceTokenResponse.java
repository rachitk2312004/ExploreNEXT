package com.explorenext.notification.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceTokenResponse {
    private UUID id;
    private String platform;
    private String deviceId;
    private String expoPushToken;
    private String appVersion;
    private String timezone;
    private Instant lastSeenAt;
}
