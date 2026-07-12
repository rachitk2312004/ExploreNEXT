package com.explorenext.auth.service;

import com.explorenext.auth.dto.request.RefreshTokenRequest;
import com.explorenext.auth.entity.RefreshToken;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.repository.RefreshTokenRepository;
import com.explorenext.auth.repository.UserRepository;
import com.explorenext.auth.repository.UserSessionRepository;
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

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SuspendedUserRefreshTest {

    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock UserRepository userRepository;
    @Mock UserSessionRepository userSessionRepository;
    @Mock TokenIssuanceService tokenIssuanceService;
    @Mock AccessSessionRegistry accessSessionRegistry;
    @Mock com.explorenext.auth.security.JwtTokenProvider jwtTokenProvider;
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
    void refreshToken_rejectsInactiveUser() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().email("u@example.com").active(false).emailVerified(true).build();
        user.setId(userId);
        RefreshToken rt = RefreshToken.builder()
                .tokenHash("hash")
                .revoked(false)
                .sessionId("sess")
                .expiresAt(Instant.now().plusSeconds(3600))
                .user(user)
                .build();

        try (MockedStatic<TokenUtils> tokens = mockStatic(TokenUtils.class)) {
            tokens.when(() -> TokenUtils.hashToken("raw")).thenReturn("hash");
            when(refreshTokenRepository.findByTokenHashAndRevokedFalseAndDeletedFalse("hash"))
                    .thenReturn(Optional.of(rt));
            when(userRepository.findByIdWithRoles(userId)).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> {
                RefreshTokenRequest req = new RefreshTokenRequest();
                req.setRefreshToken("raw");
                authService.refreshToken(req);
            })
                    .isInstanceOf(AuthException.class)
                    .hasMessageContaining("suspended");

            verify(tokenIssuanceService, never()).issueTokens(any(), any(Boolean.class), any());
        }
    }
}
