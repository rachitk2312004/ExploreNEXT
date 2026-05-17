package com.explorenext.auth.service;

import com.explorenext.auth.dto.oauth.GoogleUserInfo;
import com.explorenext.auth.dto.response.AuthResponse;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GoogleOAuthService {

    private final GoogleTokenVerifier googleTokenVerifier;
    private final OAuthUserService oAuthUserService;
    private final TokenIssuanceService tokenIssuanceService;
    private final UserRepository userRepository;

    @Transactional
    public AuthResponse authenticateWithIdToken(String idToken, boolean rememberMe, HttpServletRequest request) {
        GoogleUserInfo googleUser = googleTokenVerifier.verifyIdToken(idToken);
        User user = oAuthUserService.resolveGoogleUser(googleUser);
        User loaded = userRepository.findByIdWithRoles(user.getId()).orElse(user);
        return tokenIssuanceService.issueTokens(loaded, rememberMe, request);
    }

    @Transactional
    public AuthResponse authenticateWebUser(User user, HttpServletRequest request) {
        User loaded = userRepository.findByIdWithRoles(user.getId()).orElse(user);
        return tokenIssuanceService.issueTokens(loaded, false, request);
    }
}
