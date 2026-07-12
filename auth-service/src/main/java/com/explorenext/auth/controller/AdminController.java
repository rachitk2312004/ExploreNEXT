package com.explorenext.auth.controller;

import com.explorenext.auth.dto.request.PartnerApprovalRequest;
import com.explorenext.auth.dto.request.SubscriptionUpdateRequest;
import com.explorenext.auth.dto.response.ApiResponse;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.entity.PartnerProfile;
import com.explorenext.auth.security.SecurityUtils;
import com.explorenext.auth.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Admin partner approval, user management, subscriptions")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/partner-profiles/pending")
    @Operation(summary = "List legacy auth partner profiles pending approval")
    public ResponseEntity<ApiResponse<Page<PartnerProfile>>> listPendingPartners(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<PartnerProfile> partners = adminService.listPendingPartners(pageable);
        return ResponseEntity.ok(ApiResponse.success("Pending partners retrieved", partners));
    }

    @PutMapping("/partner-profiles/{partnerProfileId}/approval")
    @Operation(summary = "Approve or reject a legacy auth partner profile")
    public ResponseEntity<ApiResponse<UserResponse>> approvePartner(
            @PathVariable UUID partnerProfileId,
            @Valid @RequestBody PartnerApprovalRequest request) {
        UserResponse user = adminService.approvePartner(partnerProfileId, request, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.success("Partner status updated", user));
    }

    @PutMapping("/users/{userId}/suspend")
    @Operation(summary = "Suspend or unsuspend a user account")
    public ResponseEntity<ApiResponse<UserResponse>> suspendUser(
            @PathVariable UUID userId,
            @RequestParam boolean suspend) {
        UserResponse user = adminService.suspendUser(userId, suspend);
        return ResponseEntity.ok(ApiResponse.success(suspend ? "User suspended" : "User unsuspended", user));
    }

    @PutMapping("/users/{userId}/subscription")
    @Operation(summary = "Manage user subscription")
    public ResponseEntity<ApiResponse<UserResponse>> manageSubscription(
            @PathVariable UUID userId,
            @Valid @RequestBody SubscriptionUpdateRequest request) {
        UserResponse user = adminService.manageUserSubscription(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Subscription updated", user));
    }
}
