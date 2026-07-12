package com.explorenext.auth.controller;

import com.explorenext.auth.dto.request.CompleteProfileRequest;
import com.explorenext.auth.dto.request.UpdateProfileRequest;
import com.explorenext.auth.dto.response.ApiResponse;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.enums.DocumentType;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.security.SecurityUtils;
import com.explorenext.auth.service.ProfileService;
import com.explorenext.auth.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Profile management and subscriptions")
public class UserController {

    private final ProfileService profileService;
    private final SubscriptionService subscriptionService;

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser() {
        UserResponse user = profileService.getCurrentUser(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.success("User retrieved", user));
    }

    @PostMapping("/profile/complete")
    @Operation(summary = "Complete user profile after first login")
    public ResponseEntity<ApiResponse<UserResponse>> completeProfile(@Valid @RequestBody CompleteProfileRequest request) {
        UserResponse user = profileService.completeProfile(SecurityUtils.getCurrentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Profile completed", user));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update user profile")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        UserResponse user = profileService.updateProfile(SecurityUtils.getCurrentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Profile updated", user));
    }

    @PostMapping(value = "/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload identity or profile documents to Cloudinary")
    public ResponseEntity<ApiResponse<UserResponse>> uploadDocument(
            @RequestParam MultipartFile file,
            @RequestParam DocumentType documentType) {
        UserResponse user = profileService.uploadDocument(SecurityUtils.getCurrentUserId(), file, documentType);
        return ResponseEntity.ok(ApiResponse.success("Document uploaded", user));
    }

    @GetMapping("/subscription")
    @Operation(summary = "Get current subscription status")
    public ResponseEntity<ApiResponse<UserResponse>> getSubscription() {
        UserResponse user = subscriptionService.getSubscription(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.success("Subscription retrieved", user));
    }

    @PostMapping("/subscription/upgrade")
    @Operation(summary = "Deprecated — use POST /api/v1/users/subscription/checkout")
    public ResponseEntity<ApiResponse<UserResponse>> upgradeSubscription() {
        throw new AuthException(
                "Direct upgrade is disabled. Complete payment via POST /api/v1/users/subscription/checkout",
                ErrorCode.PAYMENT_ERROR,
                HttpStatus.GONE);
    }
}
