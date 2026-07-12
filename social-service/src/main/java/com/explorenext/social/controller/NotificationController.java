package com.explorenext.social.controller;

import com.explorenext.social.dto.response.ApiResponse;
import com.explorenext.social.dto.response.CursorPageResponse;
import com.explorenext.social.dto.response.NotificationResponse;
import com.explorenext.social.security.SecurityUtils;
import com.explorenext.social.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/social/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<ApiResponse<CursorPageResponse<NotificationResponse>>> list(
            @RequestParam(defaultValue = "20") int size) {
        var userId = SecurityUtils.currentUserId();
        return ResponseEntity.ok(ApiResponse.success("Notifications",
                notificationService.list(userId, size)));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable String id) {
        notificationService.markRead(id);
        return ResponseEntity.ok(ApiResponse.success("Marked read", null));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount() {
        long count = notificationService.unreadCount(SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("Unread count", Map.of("count", count)));
    }
}
