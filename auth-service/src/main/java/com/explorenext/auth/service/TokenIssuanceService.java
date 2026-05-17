package com.explorenext.auth.service;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.dto.response.AuthResponse;
import com.explorenext.auth.entity.RefreshToken;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserSession;
import com.explorenext.auth.mapper.UserMapper;
import com.explorenext.auth.repository.RefreshTokenRepository;
import com.explorenext.auth.repository.UserSessionRepository;
import com.explorenext.auth.security.JwtTokenProvider;
import com.explorenext.auth.security.UserPrincipal;
import com.explorenext.auth.util.TokenUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Transactional
    public AuthResponse issueTokens(User user, boolean rememberMe, HttpServletRequest httpRequest) {
        UserPrincipal principal = new UserPrincipal(user);
        String sessionId = UUID.randomUUID().toString();

        UserSession session = UserSession.builder()
                .user(user)
                .sessionId(sessionId)
                .deviceInfo(httpRequest != null ? httpRequest.getHeader("User-Agent") : null)
                .ipAddress(httpRequest != null ? getClientIp(httpRequest) : null)
                .userAgent(httpRequest != null ? httpRequest.getHeader("User-Agent") : null)
                .lastActiveAt(Instant.now())
                .active(true)
                .build();
        userSessionRepository.save(session);

        String accessToken = jwtTokenProvider.generateAccessToken(principal, sessionId);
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
                .build();
        refreshTokenRepository.save(refreshToken);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshTokenValue)
                .tokenType("Bearer")
                .expiresIn(appProperties.getJwt().getAccessExpirationMs() / 1000)
                .user(userMapper.toResponse(user))
                .build();
    }

    private String getClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
