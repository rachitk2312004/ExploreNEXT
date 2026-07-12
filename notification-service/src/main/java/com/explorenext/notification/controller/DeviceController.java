package com.explorenext.notification.controller;

import com.explorenext.notification.dto.request.DeviceRegisterRequest;
import com.explorenext.notification.dto.response.ApiResponse;
import com.explorenext.notification.dto.response.DeviceTokenResponse;
import com.explorenext.notification.security.SecurityUtils;
import com.explorenext.notification.service.DeviceTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/devices")
@RequiredArgsConstructor
@Tag(name = "Devices")
public class DeviceController {
    private final DeviceTokenService deviceTokenService;

    @PostMapping("/register")
    @Operation(summary = "Register or refresh a device push token")
    public ResponseEntity<ApiResponse<DeviceTokenResponse>> register(
            @Valid @RequestBody DeviceRegisterRequest req) {
        DeviceTokenResponse token = deviceTokenService.register(SecurityUtils.currentUserId(), req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Device registered", token));
    }

    @GetMapping
    @Operation(summary = "List registered devices for the current user")
    public ResponseEntity<ApiResponse<List<DeviceTokenResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success("Devices",
                deviceTokenService.listForUser(SecurityUtils.currentUserId())));
    }

    @DeleteMapping("/{deviceId}")
    @Operation(summary = "Unregister a device")
    public ResponseEntity<ApiResponse<Void>> unregister(@PathVariable String deviceId) {
        deviceTokenService.unregister(SecurityUtils.currentUserId(), deviceId);
        return ResponseEntity.ok(ApiResponse.success("Device unregistered", null));
    }
}
