package com.explorenext.social.controller;

import com.explorenext.social.dto.request.ModerateReviewRequest;
import com.explorenext.social.dto.request.SuspendUserRequest;
import com.explorenext.social.dto.response.*;
import com.explorenext.social.enums.AnalyticsPeriod;
import com.explorenext.social.security.SecurityUtils;
import com.explorenext.social.service.AdminAnalyticsService;
import com.explorenext.social.service.ModerationService;
import com.explorenext.social.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {
    private final AdminAnalyticsService analyticsService;
    private final ModerationService moderationService;
    private final ReportService reportService;

    @GetMapping("/analytics")
    public ResponseEntity<ApiResponse<AdminAnalyticsResponse>> analytics(
            @RequestParam(defaultValue = "DAYS_30") AnalyticsPeriod period) {
        return ResponseEntity.ok(ApiResponse.success("Analytics", analyticsService.analytics(period)));
    }

    @GetMapping("/moderation/queue")
    public ResponseEntity<ApiResponse<PageResponse<VerifiedReviewResponse>>> moderationQueue(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Moderation queue",
                moderationService.moderationQueue(page, size)));
    }

    @PostMapping("/reviews/{id}/approve")
    public ResponseEntity<ApiResponse<VerifiedReviewResponse>> approve(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Review approved",
                moderationService.approveReview(id, SecurityUtils.currentUserId())));
    }

    @PostMapping("/reviews/{id}/reject")
    public ResponseEntity<ApiResponse<VerifiedReviewResponse>> reject(
            @PathVariable UUID id, @RequestBody(required = false) ModerateReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Review rejected",
                moderationService.rejectReview(id, SecurityUtils.currentUserId(), request)));
    }

    @DeleteMapping("/posts/{id}")
    public ResponseEntity<ApiResponse<Void>> removePost(@PathVariable String id) {
        moderationService.removePost(id, SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("Post removed", null));
    }

    @PostMapping("/users/{userId}/suspend")
    public ResponseEntity<ApiResponse<Void>> suspend(
            @PathVariable UUID userId, @Valid @RequestBody SuspendUserRequest request) {
        moderationService.suspendUser(userId, SecurityUtils.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("User status updated", null));
    }

    @GetMapping("/reports/queue")
    public ResponseEntity<ApiResponse<PageResponse<ReportResponse>>> reportsQueue(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reports queue", reportService.openQueue(page, size)));
    }
}
