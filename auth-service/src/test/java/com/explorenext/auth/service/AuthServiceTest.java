package com.explorenext.auth.service;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.dto.request.LoginRequest;
import com.explorenext.auth.dto.request.RegisterRequest;
import com.explorenext.auth.dto.request.VerifyEmailRequest;
import com.explorenext.auth.dto.response.AuthResponse;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.entity.EmailVerificationToken;
import com.explorenext.auth.entity.Role;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserRole;
import com.explorenext.auth.enums.AuthProvider;
import com.explorenext.auth.enums.RegistrationRole;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.mapper.UserMapper;
import com.explorenext.auth.repository.EmailVerificationTokenRepository;
import com.explorenext.auth.repository.PasswordResetTokenRepository;
import com.explorenext.auth.repository.RefreshTokenRepository;
import com.explorenext.auth.repository.RoleRepository;
import com.explorenext.auth.repository.UserRepository;
import com.explorenext.auth.repository.UserSessionRepository;
import com.explorenext.auth.security.JwtTokenProvider;
import com.explorenext.auth.util.TokenUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private EmailVerificationTokenRepository emailVerificationTokenRepository;
    @Mock private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock private UserSessionRepository userSessionRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private EmailService emailService;
    @Mock private AppProperties appProperties;
    @Mock private UserMapper userMapper;
    @Mock private TokenIssuanceService tokenIssuanceService;
    @Mock private AccessSessionRegistry accessSessionRegistry;
    @Mock private HttpServletRequest httpServletRequest;
    @Mock private com.explorenext.auth.notification.DeviceRevocationClient deviceRevocationClient;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private AppProperties.DevProperties devProperties;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setFullName("Test User");
        registerRequest.setEmail("test@example.com");
        registerRequest.setPassword("Password1!");
        registerRequest.setPhoneNumber("9876543210");
        registerRequest.setRole(RegistrationRole.USER);
        devProperties = new AppProperties.DevProperties();
    }

    @Test
    void register_success_sendsVerificationEmail() {
        when(userRepository.existsByEmailAndDeletedFalse(anyString())).thenReturn(false);
        when(userRepository.existsByPhoneNumberAndDeletedFalse(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(roleRepository.findByNameAndDeletedFalse(RoleName.USER))
                .thenReturn(Optional.of(Role.builder().name(RoleName.USER).build()));
        when(userRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userMapper.toResponse(any())).thenReturn(UserResponse.builder().email("test@example.com").build());
        when(appProperties.getEmailVerificationOtpExpirationMinutes()).thenReturn(10);
        when(appProperties.getDev()).thenReturn(devProperties);

        UserResponse response = authService.register(registerRequest);
        assertEquals("test@example.com", response.getEmail());
        verify(userRepository).saveAndFlush(any());
        verify(emailService).sendVerificationOtp(anyString(), anyString());
    }

    @Test
    void register_autoVerify_skipsVerificationEmail() {
        devProperties.setAutoVerifyEmail(true);
        when(userRepository.existsByEmailAndDeletedFalse(anyString())).thenReturn(false);
        when(userRepository.existsByPhoneNumberAndDeletedFalse(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(roleRepository.findByNameAndDeletedFalse(RoleName.USER))
                .thenReturn(Optional.of(Role.builder().name(RoleName.USER).build()));
        when(userRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userMapper.toResponse(any())).thenReturn(UserResponse.builder().email("test@example.com").build());
        when(appProperties.getDev()).thenReturn(devProperties);

        authService.register(registerRequest);

        verify(emailService, never()).sendVerificationOtp(anyString(), anyString());
    }

    @Test
    void register_duplicateEmail() {
        when(userRepository.existsByEmailAndDeletedFalse("test@example.com")).thenReturn(true);
        assertThrows(AuthException.class, () -> authService.register(registerRequest));
    }

    @Test
    void verifyEmail_success_marksUserVerified() {
        User user = unverifiedUser();
        String otp = "123456";
        EmailVerificationToken token = EmailVerificationToken.builder()
                .user(user)
                .tokenHash(TokenUtils.hashToken(otp))
                .expiresAt(Instant.now().plus(10, ChronoUnit.MINUTES))
                .build();

        VerifyEmailRequest request = new VerifyEmailRequest();
        request.setEmail(user.getEmail());
        request.setOtp(otp);

        when(userRepository.findByEmailAndDeletedFalse(user.getEmail())).thenReturn(Optional.of(user));
        when(emailVerificationTokenRepository
                .findFirstByUserIdAndUsedFalseAndDeletedFalseOrderByCreatedAtDesc(user.getId()))
                .thenReturn(Optional.of(token));

        authService.verifyEmail(request);

        verify(userRepository).save(user);
        assert user.isEmailVerified();
        assert user.isActive();
    }

    @Test
    void verifyEmail_invalidOtp_isRejected() {
        User user = unverifiedUser();
        VerifyEmailRequest request = new VerifyEmailRequest();
        request.setEmail(user.getEmail());
        request.setOtp("999999");

        when(userRepository.findByEmailAndDeletedFalse(user.getEmail())).thenReturn(Optional.of(user));
        when(emailVerificationTokenRepository
                .findFirstByUserIdAndUsedFalseAndDeletedFalseOrderByCreatedAtDesc(user.getId()))
                .thenReturn(Optional.of(EmailVerificationToken.builder()
                        .user(user)
                        .tokenHash(TokenUtils.hashToken("123456"))
                        .expiresAt(Instant.now().plus(10, ChronoUnit.MINUTES))
                        .build()));

        assertThrows(AuthException.class, () -> authService.verifyEmail(request));
    }

    @Test
    void resendVerification_sendsNewOtp() {
        User user = unverifiedUser();
        when(userRepository.findByEmailAndDeletedFalse(user.getEmail())).thenReturn(Optional.of(user));
        when(appProperties.getEmailVerificationOtpExpirationMinutes()).thenReturn(10);

        authService.resendVerification(user.getEmail());

        verify(emailVerificationTokenRepository).invalidateActiveByUserId(eq(user.getId()), any());
        verify(emailVerificationTokenRepository).save(any(EmailVerificationToken.class));
        verify(emailService).sendVerificationOtp(eq(user.getEmail()), anyString());
    }

    @Test
    void login_afterVerification_issuesTokens() {
        User user = verifiedUser();
        LoginRequest request = new LoginRequest();
        request.setEmail(user.getEmail());
        request.setPassword("Password1!");

        AuthResponse tokens = AuthResponse.builder().accessToken("access").build();

        when(userRepository.findByEmailWithRoles(user.getEmail())).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(null);
        when(tokenIssuanceService.issueTokens(user, false, httpServletRequest)).thenReturn(tokens);

        AuthResponse response = authService.login(request, httpServletRequest);

        assertEquals("access", response.getAccessToken());
        verify(tokenIssuanceService).issueTokens(user, false, httpServletRequest);
    }

    @Test
    void login_beforeVerification_isRejected() {
        User user = unverifiedUser();
        LoginRequest request = new LoginRequest();
        request.setEmail(user.getEmail());
        request.setPassword("Password1!");

        when(userRepository.findByEmailWithRoles(user.getEmail())).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any()))
                .thenThrow(new DisabledException("User is disabled"));

        assertThrows(DisabledException.class, () -> authService.login(request, httpServletRequest));
    }

    private static User verifiedUser() {
        Role role = Role.builder().name(RoleName.USER).build();
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("hashed")
                .authProvider(AuthProvider.LOCAL)
                .emailVerified(true)
                .active(true)
                .build();
        user.setId(UUID.randomUUID());
        UserRole userRole = UserRole.builder().user(user).role(role).build();
        user.getUserRoles().add(userRole);
        return user;
    }

    private static User unverifiedUser() {
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("hashed")
                .authProvider(AuthProvider.LOCAL)
                .emailVerified(false)
                .active(false)
                .build();
        user.setId(UUID.randomUUID());
        return user;
    }
}
