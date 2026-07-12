package com.explorenext.auth.service;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.dto.response.AuthResponse;
import com.explorenext.auth.entity.RefreshToken;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserSession;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.mapper.UserMapper;
import com.explorenext.auth.repository.RefreshTokenRepository;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.UserSessionRepository;
import com.explorenext.auth.security.ClientIpResolver;
import com.explorenext.auth.security.JwtTokenProvider;
import com.explorenext.auth.security.UserPrincipal;
import com.explorenext.auth.subscription.SubscriptionLifecycleService;
import com.explorenext.auth.util.TokenUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TokenIssuanceService {

    private final UserSessionRepository userSessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final AppProperties appProperties;
    private final UserMapper userMapper;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionLifecycleService lifecycleService;
    private final AccessSessionRegistry accessSessionRegistry;
    private final ClientIpResolver clientIpResolver;

    @Transactional
    public AuthResponse issueTokens(User user, boolean rememberMe, HttpServletRequest httpRequest) {
        if (!user.isActive()) {
            throw new AuthException("Account is suspended or inactive",
                    ErrorCode.AUTHORIZATION_ERROR, HttpStatus.FORBIDDEN);
        }
        if (!user.isEmailVerified()) {
            throw new AuthException("Please verify your email before continuing",
                    ErrorCode.EMAIL_NOT_VERIFIED, HttpStatus.FORBIDDEN);
        }

        subscriptionRepository.findByUserAndDeletedFalse(user).ifPresent(sub ->
                lifecycleService.syncRoleForEntitlement(user, sub));

        UserPrincipal principal = new UserPrincipal(user);
        boolean premiumEntitled = subscriptionRepository.findByUserAndDeletedFalse(user)
                .map(lifecycleService::isPremiumEntitled)
                .orElse(false);
        String sessionId = UUID.randomUUID().toString();

        UserSession session = UserSession.builder()
                .user(user)
                .sessionId(sessionId)
                .deviceInfo(httpRequest != null ? httpRequest.getHeader("User-Agent") : null)
                .ipAddress(httpRequest != null ? clientIpResolver.resolve(httpRequest) : null)
                .userAgent(httpRequest != null ? httpRequest.getHeader("User-Agent") : null)
                .lastActiveAt(Instant.now())
                .active(true)
                .build();
        userSessionRepository.save(session);

        long accessTtlMs = appProperties.getJwt().getAccessExpirationMs();
        accessSessionRegistry.register(sessionId, user.getId(), Duration.ofMillis(accessTtlMs).plusSeconds(60));

        String accessToken = jwtTokenProvider.generateAccessToken(principal, sessionId, premiumEntitled);
        String refreshTokenValue = TokenUtils.generateSecureToken();
        long refreshExpiryMs = rememberMe
                ? appProperties.getJwt().getRememberMeRefreshExpirationMs()
                : appProperties.getJwt().getRefreshExpirationMs();

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(TokenUtils.hashToken(refreshTokenValue))
                .expiresAt(Instant.now().plusMillis(refreshExpiryMs))
                .rememberMe(rememberMe)
                .deviceInfo(session.getDeviceInfo())
                .ipAddress(session.getIpAddress())
                .sessionId(sessionId)
                .build();
        refreshTokenRepository.save(refreshToken);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshTokenValue)
                .tokenType("Bearer")
                .expiresIn(accessTtlMs / 1000)
                .user(userMapper.toResponse(user))
                .build();
    }
}
