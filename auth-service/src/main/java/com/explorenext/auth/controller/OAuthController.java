package com.explorenext.auth.controller;

import com.explorenext.auth.dto.request.GoogleIdTokenRequest;
import com.explorenext.auth.dto.response.ApiResponse;
import com.explorenext.auth.dto.response.AuthResponse;
import com.explorenext.auth.service.social.GoogleSocialAuthProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * OAuth token exchange for mobile (React Native / Expo) and API clients.
 */
@RestController
@RequestMapping({"/api/v1/auth/oauth", "/auth/oauth"})
@RequiredArgsConstructor
@Tag(name = "OAuth", description = "Google OAuth for web redirect and mobile ID token exchange")
public class OAuthController {

    private final GoogleSocialAuthProvider googleSocialAuthProvider;

    @PostMapping("/google")
    @Operation(summary = "Verify Google ID token and return platform JWT session (mobile & SPA)")
    public ResponseEntity<ApiResponse<AuthResponse>> googleTokenExchange(
            @Valid @RequestBody GoogleIdTokenRequest request,
            HttpServletRequest httpRequest) {
        AuthResponse response = googleSocialAuthProvider.authenticateAndIssueTokens(
                request.getIdToken(), request.isRememberMe(), httpRequest);
        return ResponseEntity.ok(ApiResponse.success("Google authentication successful", response));
    }
}
