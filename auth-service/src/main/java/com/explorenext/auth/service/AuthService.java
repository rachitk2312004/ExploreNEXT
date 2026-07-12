package com.explorenext.auth.service;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.dto.request.ForgotPasswordRequest;
import com.explorenext.auth.dto.request.LoginRequest;
import com.explorenext.auth.dto.request.RefreshTokenRequest;
import com.explorenext.auth.dto.request.RegisterRequest;
import com.explorenext.auth.dto.request.ResetPasswordRequest;
import com.explorenext.auth.dto.request.VerifyEmailRequest;
import com.explorenext.auth.dto.response.AuthResponse;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.entity.EmailVerificationToken;
import com.explorenext.auth.entity.PasswordResetToken;
import com.explorenext.auth.entity.RefreshToken;
import com.explorenext.auth.entity.Role;
import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserProfile;
import com.explorenext.auth.entity.UserRole;
import com.explorenext.auth.enums.AuthProvider;
import com.explorenext.auth.enums.RegistrationRole;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.mapper.UserMapper;
import com.explorenext.auth.notification.DeviceRevocationClient;
import com.explorenext.auth.repository.EmailVerificationTokenRepository;
import com.explorenext.auth.repository.PasswordResetTokenRepository;
import com.explorenext.auth.repository.RefreshTokenRepository;
import com.explorenext.auth.repository.RoleRepository;
import com.explorenext.auth.repository.UserRepository;
import com.explorenext.auth.repository.UserSessionRepository;
import com.explorenext.auth.util.TokenUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserSessionRepository userSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final EmailService emailService;
    private final AppProperties appProperties;
    private final UserMapper userMapper;
    private final TokenIssuanceService tokenIssuanceService;
    private final AccessSessionRegistry accessSessionRegistry;
    private final com.explorenext.auth.security.JwtTokenProvider jwtTokenProvider;
    private final DeviceRevocationClient deviceRevocationClient;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailAndDeletedFalse(request.getEmail())) {
            throw new AuthException("Email already registered", ErrorCode.DUPLICATE_RESOURCE, HttpStatus.CONFLICT);
        }
        if (userRepository.existsByPhoneNumberAndDeletedFalse(request.getPhoneNumber())) {
            throw new AuthException("Phone number already registered", ErrorCode.DUPLICATE_RESOURCE, HttpStatus.CONFLICT);
        }

        RoleName roleName = request.getRole() == RegistrationRole.PARTNER ? RoleName.PARTNER : RoleName.USER;
        Role role = roleRepository.findByNameAndDeletedFalse(roleName)
                .orElseThrow(() -> new AuthException("Role not found", ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR));

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phoneNumber(request.getPhoneNumber())
                .countryCode(request.getCountryCode() != null ? request.getCountryCode() : "+91")
                .authProvider(AuthProvider.LOCAL)
                .emailVerified(false)
                .active(false)
                .profileCompleted(false)
                .build();

        UserRole userRole = UserRole.builder().user(user).role(role).build();
        user.getUserRoles().add(userRole);

        Subscription subscription = Subscription.builder()
                .user(user)
                .type(SubscriptionType.FREE)
                .status(com.explorenext.auth.enums.SubscriptionStatus.FREE)
                .active(true)
                .startDate(Instant.now())
                .build();
        user.setSubscription(subscription);

        UserProfile profile = UserProfile.builder().user(user).build();
        user.setUserProfile(profile);

        // Phase 1: partner business information is no longer collected at registration.
        // The PARTNER role is assigned here; business details are captured during the
        // booking-service onboarding wizard (POST /api/v1/partners/register).
        // partner_profiles rows created by the old flow are preserved as-is.

        if (appProperties.getDev().isAutoVerifyEmail()) {
            user.setEmailVerified(true);
            user.setActive(true);
        }

        user = userRepository.saveAndFlush(user);
        if (!user.isEmailVerified()) {
            sendVerificationEmail(user);
        }
        return userMapper.toResponse(user);
    }

    @Transactional
    public void verifyEmail(VerifyEmailRequest request) {
        User user = userRepository.findByEmailAndDeletedFalse(request.getEmail().toLowerCase())
                .orElseThrow(() -> new AuthException("Invalid verification code",
                        ErrorCode.TOKEN_INVALID, HttpStatus.BAD_REQUEST));

        if (user.isEmailVerified()) {
            throw new AuthException("Email already verified", ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST);
        }

        String hash = TokenUtils.hashToken(request.getOtp().trim());
        EmailVerificationToken verificationToken = emailVerificationTokenRepository
                .findFirstByUserIdAndUsedFalseAndDeletedFalseOrderByCreatedAtDesc(user.getId())
                .filter(t -> t.getTokenHash().equals(hash))
                .orElseThrow(() -> new AuthException("Invalid verification code",
                        ErrorCode.TOKEN_INVALID, HttpStatus.BAD_REQUEST));

        if (verificationToken.getExpiresAt().isBefore(Instant.now())) {
            throw new AuthException("Verification code expired", ErrorCode.TOKEN_EXPIRED, HttpStatus.BAD_REQUEST);
        }

        user.setEmailVerified(true);
        // Phase 1: all users (including PARTNER role) become active after email verification.
        // Partners can log in immediately to start the booking-service onboarding flow.
        // Login access is controlled by booking-service partner status checks per endpoint.
        user.setActive(true);
        verificationToken.setUsed(true);
        verificationToken.setUsedAt(Instant.now());
        userRepository.save(user);
    }

    @Transactional
    public void resendVerification(String email) {
        User user = userRepository.findByEmailAndDeletedFalse(email.toLowerCase())
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        if (user.isEmailVerified()) {
            throw new AuthException("Email already verified", ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST);
        }
        sendVerificationEmail(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        User user = userRepository.findByEmailWithRoles(request.getEmail().toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            throw new LockedException("Account is locked. Try again later.");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail().toLowerCase(), request.getPassword()));
        } catch (BadCredentialsException e) {
            handleFailedLogin(user);
            throw e;
        }

        if (!user.isEmailVerified()) {
            throw new DisabledException("Please verify your email before logging in");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        return tokenIssuanceService.issueTokens(user, request.isRememberMe(), httpRequest);
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String hash = TokenUtils.hashToken(request.getRefreshToken());
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHashAndRevokedFalseAndDeletedFalse(hash)
                .orElseThrow(() -> new AuthException("Invalid refresh token", ErrorCode.TOKEN_INVALID, HttpStatus.UNAUTHORIZED));

        if (refreshToken.getExpiresAt().isBefore(Instant.now())) {
            throw new AuthException("Refresh token expired", ErrorCode.TOKEN_EXPIRED, HttpStatus.UNAUTHORIZED);
        }

        User user = userRepository.findByIdWithRoles(refreshToken.getUser().getId())
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));

        if (!user.isActive()) {
            throw new AuthException("Account is suspended or inactive",
                    ErrorCode.AUTHORIZATION_ERROR, HttpStatus.FORBIDDEN);
        }
        if (!user.isEmailVerified()) {
            throw new AuthException("Please verify your email before continuing",
                    ErrorCode.EMAIL_NOT_VERIFIED, HttpStatus.FORBIDDEN);
        }

        // Rotate: revoke the presented refresh token and its access session.
        refreshToken.setRevoked(true);
        refreshToken.setRevokedAt(Instant.now());
        refreshTokenRepository.save(refreshToken);
        if (refreshToken.getSessionId() != null) {
            accessSessionRegistry.revoke(refreshToken.getSessionId());
            userSessionRepository.deactivateBySessionId(refreshToken.getSessionId());
        }

        return tokenIssuanceService.issueTokens(user, refreshToken.isRememberMe(), null);
    }

    @Transactional
    public void logout(String refreshToken, String accessToken) {
        String sessionId = null;
        if (refreshToken != null && !refreshToken.isBlank()) {
            String hash = TokenUtils.hashToken(refreshToken);
            var rtOpt = refreshTokenRepository.findByTokenHashAndRevokedFalseAndDeletedFalse(hash);
            if (rtOpt.isPresent()) {
                RefreshToken rt = rtOpt.get();
                rt.setRevoked(true);
                rt.setRevokedAt(Instant.now());
                refreshTokenRepository.save(rt);
                sessionId = rt.getSessionId();
            }
        }
        if ((sessionId == null || sessionId.isBlank()) && accessToken != null && !accessToken.isBlank()) {
            try {
                if (jwtTokenProvider.validateToken(accessToken)) {
                    sessionId = jwtTokenProvider.getSessionIdFromToken(accessToken);
                }
            } catch (Exception ignored) {
                // Best-effort: still clear local client state even if access JWT is malformed.
            }
        }
        if (sessionId != null && !sessionId.isBlank()) {
            accessSessionRegistry.revoke(sessionId);
            userSessionRepository.deactivateBySessionId(sessionId);
        }
    }

    @Transactional
    public void logoutAllDevices(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        refreshTokenRepository.revokeAllByUser(user, Instant.now());
        userSessionRepository.deactivateAllByUser(user);
        accessSessionRegistry.revokeAllForUser(userId);
        deviceRevocationClient.revokeAllDevicesAsync(userId);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmailAndDeletedFalse(request.getEmail().toLowerCase())
                .ifPresent(user -> {
                    String token = TokenUtils.generateSecureToken();
                    PasswordResetToken resetToken = PasswordResetToken.builder()
                            .user(user)
                            .tokenHash(TokenUtils.hashToken(token))
                            .expiresAt(Instant.now().plus(appProperties.getPasswordResetExpirationHours(), ChronoUnit.HOURS))
                            .build();
                    passwordResetTokenRepository.save(resetToken);
                    emailService.sendPasswordResetEmail(user.getEmail(), token);
                });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String hash = TokenUtils.hashToken(request.getToken());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHashAndUsedFalseAndDeletedFalse(hash)
                .orElseThrow(() -> new AuthException("Invalid or expired reset token",
                        ErrorCode.TOKEN_INVALID, HttpStatus.BAD_REQUEST));

        if (resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new AuthException("Reset token expired", ErrorCode.TOKEN_EXPIRED, HttpStatus.BAD_REQUEST);
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        resetToken.setUsed(true);
        resetToken.setUsedAt(Instant.now());
        refreshTokenRepository.revokeAllByUser(user, Instant.now());
        userSessionRepository.deactivateAllByUser(user);
        accessSessionRegistry.revokeAllForUser(user.getId());
        userRepository.save(user);
    }

    private void sendVerificationEmail(User user) {
        emailVerificationTokenRepository.invalidateActiveByUserId(user.getId(), Instant.now());

        String otp = TokenUtils.generateOtp();
        EmailVerificationToken verificationToken = EmailVerificationToken.builder()
                .user(user)
                .tokenHash(TokenUtils.hashToken(otp))
                .expiresAt(Instant.now().plus(
                        appProperties.getEmailVerificationOtpExpirationMinutes(), ChronoUnit.MINUTES))
                .build();
        emailVerificationTokenRepository.save(verificationToken);
        emailService.sendVerificationOtp(user.getEmail(), otp);
    }

    private void handleFailedLogin(User user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);
        if (attempts >= appProperties.getMaxLoginAttempts()) {
            user.setLockedUntil(Instant.now().plus(appProperties.getAccountLockDurationMinutes(), ChronoUnit.MINUTES));
        }
        userRepository.save(user);
    }

}
