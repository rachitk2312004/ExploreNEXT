package com.explorenext.auth.service;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.dto.request.RegisterRequest;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.entity.Role;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setFullName("Test User");
        registerRequest.setEmail("test@example.com");
        registerRequest.setPassword("Password1!");
        registerRequest.setPhoneNumber("9876543210");
        registerRequest.setRole(RegistrationRole.USER);
    }

    @Test
    void register_success() {
        when(userRepository.existsByEmailAndDeletedFalse(anyString())).thenReturn(false);
        when(userRepository.existsByPhoneNumberAndDeletedFalse(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(roleRepository.findByNameAndDeletedFalse(RoleName.USER))
                .thenReturn(Optional.of(Role.builder().name(RoleName.USER).build()));
        when(userRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userMapper.toResponse(any())).thenReturn(UserResponse.builder().email("test@example.com").build());
        when(appProperties.getEmailVerificationOtpExpirationMinutes()).thenReturn(10);
        when(appProperties.getDev()).thenReturn(new AppProperties.DevProperties());

        UserResponse response = authService.register(registerRequest);
        assertEquals("test@example.com", response.getEmail());
        verify(userRepository).saveAndFlush(any());
        verify(emailService).sendVerificationOtp(anyString(), anyString());
    }

    @Test
    void register_duplicateEmail() {
        when(userRepository.existsByEmailAndDeletedFalse("test@example.com")).thenReturn(true);
        assertThrows(AuthException.class, () -> authService.register(registerRequest));
    }
}
