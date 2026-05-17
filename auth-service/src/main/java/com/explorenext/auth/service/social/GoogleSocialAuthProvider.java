package com.explorenext.auth.service.social;

import com.explorenext.auth.dto.oauth.GoogleUserInfo;
import com.explorenext.auth.dto.response.AuthResponse;
import com.explorenext.auth.enums.SocialProvider;
import com.explorenext.auth.service.GoogleOAuthService;
import com.explorenext.auth.service.GoogleTokenVerifier;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Google implementation of {@link SocialAuthProvider} for extensible multi-provider OAuth.
 */
@Component
@RequiredArgsConstructor
public class GoogleSocialAuthProvider implements SocialAuthProvider {

    private final GoogleTokenVerifier googleTokenVerifier;
    private final GoogleOAuthService googleOAuthService;

    @Override
    public SocialProvider provider() {
        return SocialProvider.GOOGLE;
    }

    @Override
    public SocialUserInfo authenticate(String idToken) {
        GoogleUserInfo info = googleTokenVerifier.verifyIdToken(idToken);
        return new SocialUserInfo(info.googleId(), info.email(), info.fullName());
    }

    public AuthResponse authenticateAndIssueTokens(String idToken, boolean rememberMe, HttpServletRequest request) {
        return googleOAuthService.authenticateWithIdToken(idToken, rememberMe, request);
    }
}
