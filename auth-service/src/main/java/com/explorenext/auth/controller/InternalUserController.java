package com.explorenext.auth.controller;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.dto.request.ActivateUserRequest;
import com.explorenext.auth.dto.request.PartnerStatusRequest;
import com.explorenext.auth.dto.response.ApiResponse;
import com.explorenext.auth.enums.PartnerStatus;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.security.SecureSecretEquals;
import com.explorenext.auth.service.AdminService;
import com.explorenext.auth.subscription.SubscriptionLifecycleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.explorenext.auth.dto.request.InternalChangePasswordRequest;
import com.explorenext.auth.dto.request.InternalProfileUpdateRequest;
import jakarta.validation.Valid;

import java.util.Map;
import java.util.UUID;

/**
 * Internal API consumed only by peer microservices (booking-service).
 * Not exposed to the public internet; protected by X-Service-Key header.
 */
@RestController
@RequestMapping("/api/v1/internal/users")
@RequiredArgsConstructor
@Tag(name = "Internal (service-to-service)")
public class InternalUserController {

    private final AdminService adminService;
    private final AppProperties appProperties;
    private final SubscriptionLifecycleService lifecycleService;

    @PostMapping("/{userId}/activate")
    public ResponseEntity<ApiResponse<Void>> activate(
            @PathVariable UUID userId,
            @RequestHeader("X-Service-Key") String serviceKey,
            @RequestBody(required = false) ActivateUserRequest body) {
        validateKey(serviceKey);
        UUID bookingPartnerId = body != null ? body.getBookingPartnerId() : null;
        adminService.activateUser(userId, bookingPartnerId);
        return ResponseEntity.ok(ApiResponse.success("User activated", null));
    }

    /**
     * Called by booking-service immediately after partner onboarding registration.
     * Stores bookingPartnerId on the user row with status=PENDING; does not change user.active.
     */
    @PostMapping("/{userId}/partner-link")
    public ResponseEntity<ApiResponse<Void>> partnerLink(
            @PathVariable UUID userId,
            @RequestHeader("X-Service-Key") String serviceKey,
            @RequestBody ActivateUserRequest body) {
        validateKey(serviceKey);
        adminService.linkBookingPartner(userId, body.getBookingPartnerId());
        return ResponseEntity.ok(ApiResponse.success("Partner linked", null));
    }

    /**
     * Called by booking-service on approve / reject / suspend to keep the denormalised
     * bookingPartnerStatus in sync. Does not change user.active.
     */
    @PostMapping("/{userId}/partner-status")
    public ResponseEntity<ApiResponse<Void>> partnerStatus(
            @PathVariable UUID userId,
            @RequestHeader("X-Service-Key") String serviceKey,
            @RequestBody PartnerStatusRequest body) {
        validateKey(serviceKey);
        PartnerStatus status = PartnerStatus.valueOf(body.getStatus().toUpperCase());
        adminService.updateBookingPartnerStatus(userId, status);
        return ResponseEntity.ok(ApiResponse.success("Partner status updated", null));
    }

    @PostMapping("/{userId}/deactivate")
    public ResponseEntity<ApiResponse<Void>> deactivate(
            @PathVariable UUID userId,
            @RequestHeader("X-Service-Key") String serviceKey) {
        validateKey(serviceKey);
        adminService.deactivateUser(userId);
        return ResponseEntity.ok(ApiResponse.success("User deactivated", null));
    }

    @GetMapping("/{userId}/summary")
    public ResponseEntity<ApiResponse<Map<String, String>>> summary(
            @PathVariable UUID userId,
            @RequestHeader("X-Service-Key") String serviceKey) {
        validateKey(serviceKey);
        return ResponseEntity.ok(ApiResponse.success("User summary", adminService.getUserSummary(userId)));
    }

    @PostMapping("/{userId}/profile")
    public ResponseEntity<ApiResponse<Void>> updateProfile(
            @PathVariable UUID userId,
            @RequestHeader("X-Service-Key") String serviceKey,
            @Valid @RequestBody InternalProfileUpdateRequest body) {
        validateKey(serviceKey);
        adminService.updateFullName(userId, body.getFullName());
        return ResponseEntity.ok(ApiResponse.success("Profile updated", null));
    }

    @PostMapping("/{userId}/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @PathVariable UUID userId,
            @RequestHeader("X-Service-Key") String serviceKey,
            @Valid @RequestBody InternalChangePasswordRequest body) {
        validateKey(serviceKey);
        adminService.changePassword(userId, body.getCurrentPassword(), body.getNewPassword());
        return ResponseEntity.ok(ApiResponse.success("Password changed", null));
    }

    @GetMapping("/{userId}/premium-entitlement")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> premiumEntitlement(
            @PathVariable UUID userId,
            @RequestHeader("X-Service-Key") String serviceKey) {
        validateKey(serviceKey);
        boolean entitled = lifecycleService.isUserPremiumEntitled(userId);
        return ResponseEntity.ok(ApiResponse.success("Premium entitlement", Map.of("premiumEntitled", entitled)));
    }

    private void validateKey(String key) {
        if (!SecureSecretEquals.matches(appProperties.getInternalServiceKey(), key)) {
            throw new AuthException("Invalid or missing service key",
                    ErrorCode.AUTHENTICATION_ERROR, HttpStatus.UNAUTHORIZED);
        }
    }
}
