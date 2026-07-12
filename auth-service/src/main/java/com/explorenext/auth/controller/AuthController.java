package com.explorenext.auth.controller;

import com.explorenext.auth.dto.request.ForgotPasswordRequest;
import com.explorenext.auth.dto.request.LoginRequest;
import com.explorenext.auth.dto.request.RefreshTokenRequest;
import com.explorenext.auth.dto.request.RegisterRequest;
import com.explorenext.auth.dto.request.ResetPasswordRequest;
import com.explorenext.auth.dto.request.VerifyEmailRequest;
import com.explorenext.auth.dto.response.ApiResponse;
import com.explorenext.auth.dto.response.AuthResponse;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.security.SecurityUtils;
import com.explorenext.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register, login, token refresh, password reset")
public class AuthController {

    private final AuthService authService;
    private final com.explorenext.auth.service.OAuthAuthorizationCodeService authorizationCodeService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user or partner account")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Registration successful. Enter the verification code sent to your email.", user));
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Verify email using 6-digit OTP sent to inbox")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        authService.verifyEmail(request);
        return ResponseEntity.ok(ApiResponse.success("Email verified successfully", null));
    }

    @PostMapping("/resend-verification")
    @Operation(summary = "Resend email verification OTP")
    public ResponseEntity<ApiResponse<Void>> resendVerification(@RequestParam String email) {
        authService.resendVerification(email);
        return ResponseEntity.ok(ApiResponse.success("Verification email sent if account exists", null));
    }

    @PostMapping("/oauth/exchange")
    @Operation(summary = "Exchange a one-time OAuth authorization code for tokens (web Google redirect flow)")
    public ResponseEntity<ApiResponse<AuthResponse>> exchangeOAuthCode(
            @Valid @RequestBody com.explorenext.auth.dto.request.OAuthCodeExchangeRequest request) {
        AuthResponse response = authorizationCodeService.exchange(request.getCode());
        return ResponseEntity.ok(ApiResponse.success("OAuth exchange successful", response));
    }

    @GetMapping("/oauth/google/url")
    @Operation(summary = "Web flow entry — redirect browser to GET /oauth2/authorization/google")
    public ResponseEntity<ApiResponse<java.util.Map<String, String>>> googleOAuthWebUrl() {
        return ResponseEntity.ok(ApiResponse.success(
                "Open this URL in the browser to start Google OAuth",
                java.util.Map.of("authorizationUrl", "/oauth2/authorization/google")));
    }

    @PostMapping("/login")
    @Operation(summary = "Login with email and password")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        AuthResponse response = authService.login(request, httpRequest);
        return ResponseEntity.ok(ApiResponse.success("Login successful", response));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token using refresh token")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.success("Token refreshed", response));
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout current session (revokes refresh + access session)")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader(value = "X-Refresh-Token", required = false) String refreshToken,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        String access = null;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            access = authorization.substring(7);
        }
        authService.logout(refreshToken, access);
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully", null));
    }

    @PostMapping("/logout-all")
    @Operation(summary = "Logout from all devices")
    public ResponseEntity<ApiResponse<Void>> logoutAll() {
        authService.logoutAllDevices(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.success("Logged out from all devices", null));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request password reset email")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.success("If the email exists, a reset link has been sent", null));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using token from email")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password reset successful", null));
    }
}
