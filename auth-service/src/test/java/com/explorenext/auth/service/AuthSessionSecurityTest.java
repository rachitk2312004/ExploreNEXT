package com.explorenext.auth.service;

import com.explorenext.auth.dto.request.RefreshTokenRequest;
import com.explorenext.auth.entity.RefreshToken;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.repository.RefreshTokenRepository;
import com.explorenext.auth.repository.UserRepository;
import com.explorenext.auth.repository.UserSessionRepository;
import com.explorenext.auth.security.JwtTokenProvider;
import com.explorenext.auth.util.TokenUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthSessionSecurityTest {

    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock UserRepository userRepository;
    @Mock UserSessionRepository userSessionRepository;
    @Mock TokenIssuanceService tokenIssuanceService;
    @Mock AccessSessionRegistry accessSessionRegistry;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock com.explorenext.auth.repository.RoleRepository roleRepository;
    @Mock com.explorenext.auth.repository.EmailVerificationTokenRepository emailVerificationTokenRepository;
    @Mock com.explorenext.auth.repository.PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    @Mock org.springframework.security.authentication.AuthenticationManager authenticationManager;
    @Mock EmailService emailService;
    @Mock com.explorenext.auth.config.AppProperties appProperties;
    @Mock com.explorenext.auth.mapper.UserMapper userMapper;
    @Mock com.explorenext.auth.notification.DeviceRevocationClient deviceRevocationClient;

    @InjectMocks AuthService authService;

    @Test
    void logoutRevokesRefreshAndAccessSession() {
        String raw = "refresh-raw-token";
        String hash = "hashed";
        RefreshToken rt = RefreshToken.builder()
                .tokenHash(hash)
                .revoked(false)
                .sessionId("sess-abc")
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        try (MockedStatic<TokenUtils> tokens = mockStatic(TokenUtils.class)) {
            tokens.when(() -> TokenUtils.hashToken(raw)).thenReturn(hash);
            when(refreshTokenRepository.findByTokenHashAndRevokedFalseAndDeletedFalse(hash))
                    .thenReturn(Optional.of(rt));

            authService.logout(raw, null);

            assertTrue(rt.isRevoked());
            assertNotNull(rt.getRevokedAt());
            verify(refreshTokenRepository).save(rt);
            verify(accessSessionRegistry).revoke("sess-abc");
            verify(userSessionRepository).deactivateBySessionId("sess-abc");
        }
    }

    @Test
    void logoutUsesAccessTokenSessionWhenRefreshMissing() {
        when(jwtTokenProvider.validateToken("access-jwt")).thenReturn(true);
        when(jwtTokenProvider.getSessionIdFromToken("access-jwt")).thenReturn("sess-from-access");

        authService.logout(null, "access-jwt");

        verify(accessSessionRegistry).revoke("sess-from-access");
        verify(userSessionRepository).deactivateBySessionId("sess-from-access");
    }

    @Test
    void refreshRotatesPreviousTokenAndRevokesOldSession() {
        String raw = "refresh-raw-token";
        String hash = "hashed";
        User user = User.builder().email("a@b.com").fullName("A").active(true).emailVerified(true).build();
        user.setId(UUID.randomUUID());
        RefreshToken rt = RefreshToken.builder()
                .tokenHash(hash)
                .revoked(false)
                .rememberMe(false)
                .sessionId("old-sess")
                .expiresAt(Instant.now().plusSeconds(3600))
                .user(user)
                .build();

        try (MockedStatic<TokenUtils> tokens = mockStatic(TokenUtils.class)) {
            tokens.when(() -> TokenUtils.hashToken(raw)).thenReturn(hash);
            when(refreshTokenRepository.findByTokenHashAndRevokedFalseAndDeletedFalse(hash))
                    .thenReturn(Optional.of(rt));
            when(userRepository.findByIdWithRoles(user.getId())).thenReturn(Optional.of(user));
            when(tokenIssuanceService.issueTokens(eq(user), eq(false), isNull()))
                    .thenReturn(com.explorenext.auth.dto.response.AuthResponse.builder()
                            .accessToken("new-access")
                            .refreshToken("new-refresh")
                            .build());

            RefreshTokenRequest req = new RefreshTokenRequest();
            req.setRefreshToken(raw);
            authService.refreshToken(req);

            assertTrue(rt.isRevoked());
            verify(accessSessionRegistry).revoke("old-sess");
            verify(userSessionRepository).deactivateBySessionId("old-sess");
            verify(tokenIssuanceService).issueTokens(user, false, null);
        }
    }

    @Test
    void revokedRefreshTokenCannotRefresh() {
        try (MockedStatic<TokenUtils> tokens = mockStatic(TokenUtils.class)) {
            tokens.when(() -> TokenUtils.hashToken("revoked")).thenReturn("h");
            when(refreshTokenRepository.findByTokenHashAndRevokedFalseAndDeletedFalse("h"))
                    .thenReturn(Optional.empty());
            RefreshTokenRequest req = new RefreshTokenRequest();
            req.setRefreshToken("revoked");
            assertThrows(AuthException.class, () -> authService.refreshToken(req));
        }
    }

    @Test
    void logoutAllRevokesTokensSessionsAndAccessRegistry() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().email("a@b.com").fullName("A").build();
        user.setId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        authService.logoutAllDevices(userId);

        verify(refreshTokenRepository).revokeAllByUser(eq(user), any(Instant.class));
        verify(userSessionRepository).deactivateAllByUser(user);
        verify(accessSessionRegistry).revokeAllForUser(userId);
        verify(deviceRevocationClient).revokeAllDevicesAsync(userId);
    }
}
