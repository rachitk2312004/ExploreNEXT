package com.explorenext.notification.controller;

import com.explorenext.notification.config.AppProperties;
import com.explorenext.notification.dto.request.IngestNotificationRequest;
import com.explorenext.notification.dto.response.ApiResponse;
import com.explorenext.notification.dto.response.NotificationResponse;
import com.explorenext.notification.exception.NotificationException;
import com.explorenext.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/internal/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Internal Notifications")
public class InternalNotificationController {
    private final NotificationService notificationService;
    private final com.explorenext.notification.service.DeviceTokenService deviceTokenService;
    private final AppProperties appProperties;

    @PostMapping
    @Operation(summary = "Ingest a notification from another service")
    public ResponseEntity<ApiResponse<?>> ingest(
            @RequestHeader(value = "X-Service-Key", required = false) String serviceKey,
            @RequestHeader(value = "X-Internal-Service-Key", required = false) String legacyKey,
            @Valid @RequestBody IngestNotificationRequest request) {
        validateKey(firstNonBlank(serviceKey, legacyKey));
        Optional<NotificationResponse> result = notificationService.ingest(request);
        if (result.isEmpty()) {
            return ResponseEntity.ok(ApiResponse.success("Skipped by preferences",
                    Map.of("skipped", true)));
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Notification ingested", result.get()));
    }

    @PostMapping("/devices/revoke-all")
    @Operation(summary = "Soft-delete all push devices for a user (logout-all)")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> revokeAllDevices(
            @RequestHeader(value = "X-Service-Key", required = false) String serviceKey,
            @RequestHeader(value = "X-Internal-Service-Key", required = false) String legacyKey,
            @RequestBody Map<String, String> body) {
        validateKey(firstNonBlank(serviceKey, legacyKey));
        java.util.UUID userId = java.util.UUID.fromString(body.get("userId"));
        int n = deviceTokenService.revokeAllForUser(userId);
        return ResponseEntity.ok(ApiResponse.success("Devices revoked", Map.of("revoked", n)));
    }

    @PostMapping("/devices/revoke")
    @Operation(summary = "Soft-delete one device for a user (logout)")
    public ResponseEntity<ApiResponse<Void>> revokeDevice(
            @RequestHeader(value = "X-Service-Key", required = false) String serviceKey,
            @RequestHeader(value = "X-Internal-Service-Key", required = false) String legacyKey,
            @RequestBody Map<String, String> body) {
        validateKey(firstNonBlank(serviceKey, legacyKey));
        java.util.UUID userId = java.util.UUID.fromString(body.get("userId"));
        deviceTokenService.unregister(userId, body.get("deviceId"));
        return ResponseEntity.ok(ApiResponse.success("Device revoked", null));
    }

    private void validateKey(String key) {
        if (!com.explorenext.notification.security.SecureSecretEquals.matches(
                appProperties.getInternalServiceKey(), key)) {
            throw new NotificationException("Invalid or missing service key",
                    HttpStatus.UNAUTHORIZED, "UNAUTHORIZED");
        }
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        return null;
    }
}
