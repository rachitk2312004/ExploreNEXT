package com.explorenext.auth.notification;

import com.explorenext.auth.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/**
 * Best-effort async device revocation against notification-service.
 */
@Slf4j
@Component
public class DeviceRevocationClient {

    private final RestClient restClient;
    private final String serviceKey;

    public DeviceRevocationClient(AppProperties props) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient = RestClient.builder()
                .baseUrl(props.getNotificationServiceBaseUrl())
                .requestFactory(factory)
                .build();
        this.serviceKey = props.getInternalServiceKey();
    }

    @Async
    public void revokeAllDevicesAsync(UUID userId) {
        try {
            restClient.post()
                    .uri("/internal/v1/notifications/devices/revoke-all")
                    .header("X-Service-Key", serviceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("userId", userId.toString()))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Failed to revoke-all devices in notification-service for userId={}: {}",
                    userId, e.getMessage());
        }
    }

    @Async
    public void revokeDeviceAsync(UUID userId, String deviceId) {
        if (deviceId == null || deviceId.isBlank()) {
            return;
        }
        try {
            restClient.post()
                    .uri("/internal/v1/notifications/devices/revoke")
                    .header("X-Service-Key", serviceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("userId", userId.toString(), "deviceId", deviceId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Failed to revoke device in notification-service userId={} deviceId={}: {}",
                    userId, deviceId, e.getMessage());
        }
    }
}
