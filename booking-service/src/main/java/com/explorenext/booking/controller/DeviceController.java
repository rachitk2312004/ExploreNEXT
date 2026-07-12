package com.explorenext.booking.controller;

import com.explorenext.booking.dto.response.ApiResponse;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Legacy booking-local device registry. Push delivery uses notification-service only.
 * Clients must register at notification-service {@code /api/v1/devices}.
 */
@RestController
@RequestMapping("/api/v1/devices")
@Tag(name = "Devices (legacy)", description = "Deprecated — use notification-service device APIs")
@Hidden
public class DeviceController {

    private static final ApiResponse<Map<String, String>> GONE = ApiResponse.success(
            "Device registration moved to notification-service. Use NOTIFICATION_API /api/v1/devices.",
            Map.of(
                    "migratedTo", "notification-service",
                    "path", "/api/v1/devices/register"));

    @PostMapping("/register")
    @Operation(summary = "Deprecated — register devices on notification-service")
    public ResponseEntity<ApiResponse<Map<String, String>>> register() {
        return ResponseEntity.status(HttpStatus.GONE).body(GONE);
    }

    @GetMapping
    @Operation(summary = "Deprecated")
    public ResponseEntity<ApiResponse<Map<String, String>>> list() {
        return ResponseEntity.status(HttpStatus.GONE).body(GONE);
    }

    @DeleteMapping("/{deviceId}")
    @Operation(summary = "Deprecated")
    public ResponseEntity<ApiResponse<Map<String, String>>> unregister(@PathVariable String deviceId) {
        return ResponseEntity.status(HttpStatus.GONE).body(GONE);
    }
}
