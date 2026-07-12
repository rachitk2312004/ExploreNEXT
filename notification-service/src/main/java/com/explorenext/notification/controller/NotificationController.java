package com.explorenext.notification.controller;

import com.explorenext.notification.dto.request.UpdatePreferencesRequest;
import com.explorenext.notification.dto.response.ApiResponse;
import com.explorenext.notification.dto.response.NotificationPreferenceResponse;
import com.explorenext.notification.dto.response.NotificationResponse;
import com.explorenext.notification.dto.response.PageResponse;
import com.explorenext.notification.security.SecurityUtils;
import com.explorenext.notification.service.NotificationService;
import com.explorenext.notification.service.PreferenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications")
public class NotificationController {
    private final NotificationService notificationService;
    private final PreferenceService preferenceService;

    @GetMapping
    @Operation(summary = "List notifications for the current user")
    public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID userId = SecurityUtils.currentUserId();
        return ResponseEntity.ok(ApiResponse.success("Notifications",
                notificationService.list(userId, page, Math.min(size, 100))));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Unread notification count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount() {
        return ResponseEntity.ok(ApiResponse.success("Unread count",
                notificationService.unreadCount(SecurityUtils.currentUserId())));
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markRead(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Marked read",
                notificationService.markRead(SecurityUtils.currentUserId(), id)));
    }

    @PostMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllRead() {
        return ResponseEntity.ok(ApiResponse.success("All marked read",
                notificationService.markAllRead(SecurityUtils.currentUserId())));
    }

    @GetMapping("/preferences")
    @Operation(summary = "Get notification preferences")
    public ResponseEntity<ApiResponse<NotificationPreferenceResponse>> getPreferences() {
        return ResponseEntity.ok(ApiResponse.success("Preferences",
                preferenceService.getPreferences(SecurityUtils.currentUserId())));
    }

    @PutMapping("/preferences")
    @Operation(summary = "Update notification preferences")
    public ResponseEntity<ApiResponse<NotificationPreferenceResponse>> updatePreferences(
            @Valid @RequestBody UpdatePreferencesRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Preferences updated",
                preferenceService.updatePreferences(SecurityUtils.currentUserId(), request)));
    }
}
