package com.explorenext.auth.service;

import com.explorenext.auth.dto.oauth.GoogleUserInfo;
import com.explorenext.auth.entity.Role;
import com.explorenext.auth.entity.SocialAccount;
import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserProfile;
import com.explorenext.auth.entity.UserRole;
import com.explorenext.auth.enums.AuthProvider;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.enums.SocialProvider;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.repository.RoleRepository;
import com.explorenext.auth.repository.SocialAccountRepository;
import com.explorenext.auth.repository.UserRepository;
import com.explorenext.auth.util.TokenUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Provider-agnostic OAuth user resolution: find, link, or create accounts.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OAuthUserService {

    private final UserRepository userRepository;
    private final SocialAccountRepository socialAccountRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User resolveGoogleUser(GoogleUserInfo googleUser) {
        requireGoogleEmailVerified(googleUser);
        return socialAccountRepository.findByProviderAndProviderUserIdWithUser(SocialProvider.GOOGLE, googleUser.googleId())
                .map(SocialAccount::getUser)
                .or(() -> userRepository.findByProviderIdWithRoles(googleUser.googleId()))
                .or(() -> userRepository.findByAuthProviderAndProviderIdWithRoles(AuthProvider.GOOGLE, googleUser.googleId()))
                .or(() -> userRepository.findByEmailWithRoles(googleUser.email()))
                .map(existing -> linkGoogleAccount(existing, googleUser))
                .orElseGet(() -> createGoogleUser(googleUser));
    }

    /**
     * Google accounts are trusted only when Google explicitly reports {@code email_verified=true}.
     * Missing/false claims must not create, link, activate, or lead to token issuance.
     */
    static void requireGoogleEmailVerified(GoogleUserInfo googleUser) {
        if (googleUser == null || googleUser.email() == null || googleUser.email().isBlank()) {
            throw new AuthException("Google account email is required",
                    ErrorCode.AUTHENTICATION_ERROR, HttpStatus.UNAUTHORIZED);
        }
        if (!googleUser.emailVerified()) {
            throw new AuthException(
                    "Google account email is not verified. Verify the email with Google and try again.",
                    ErrorCode.AUTHENTICATION_ERROR, HttpStatus.UNAUTHORIZED);
        }
    }

    private User linkGoogleAccount(User user, GoogleUserInfo googleUser) {
        log.info("Linking Google account to existing user {}", user.getEmail());

        if (user.getProviderId() == null) {
            user.setProviderId(googleUser.googleId());
        } else if (!user.getProviderId().equals(googleUser.googleId())) {
            throw new AuthException("This email is linked to a different Google account",
                    ErrorCode.AUTHENTICATION_ERROR, HttpStatus.CONFLICT);
        }

        user.setEmailVerified(true);
        // Do not change active/suspension state on Google link — preserve admin suspension.
        applyGoogleProfile(user, googleUser);
        ensureGoogleSocialAccount(user, googleUser);
        return userRepository.save(user);
    }

    private User createGoogleUser(GoogleUserInfo googleUser) {
        log.info("Creating new Google user for {}", googleUser.email());

        Role userRole = roleRepository.findByNameAndDeletedFalse(RoleName.USER)
                .orElseThrow(() -> new AuthException("Role not found", ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR));

        User user = User.builder()
                .fullName(googleUser.fullName() != null ? googleUser.fullName() : googleUser.email())
                .email(googleUser.email())
                .passwordHash(passwordEncoder.encode(TokenUtils.generateSecureToken()))
                .phoneNumber(null)
                .countryCode("+91")
                .authProvider(AuthProvider.GOOGLE)
                .providerId(googleUser.googleId())
                .profileImageUrl(googleUser.profilePictureUrl())
                .emailVerified(true)
                .active(true)
                .profileCompleted(false)
                .build();

        user.getUserRoles().add(UserRole.builder().user(user).role(userRole).build());
        user.setSubscription(Subscription.builder()
                .user(user)
                .type(SubscriptionType.FREE)
                .status(com.explorenext.auth.enums.SubscriptionStatus.FREE)
                .active(true)
                .startDate(Instant.now())
                .build());

        UserProfile profile = UserProfile.builder()
                .user(user)
                .profilePictureUrl(googleUser.profilePictureUrl())
                .build();
        user.setUserProfile(profile);
        ensureGoogleSocialAccount(user, googleUser);

        return userRepository.save(user);
    }

    private void ensureGoogleSocialAccount(User user, GoogleUserInfo googleUser) {
        boolean linked = user.getSocialAccounts().stream()
                .anyMatch(sa -> sa.getProvider() == SocialProvider.GOOGLE
                        && sa.getProviderUserId().equals(googleUser.googleId()));
        if (!linked) {
            SocialAccount account = SocialAccount.builder()
                    .user(user)
                    .provider(SocialProvider.GOOGLE)
                    .providerUserId(googleUser.googleId())
                    .email(googleUser.email())
                    .build();
            user.getSocialAccounts().add(account);
        }
    }

    private void applyGoogleProfile(User user, GoogleUserInfo googleUser) {
        if (googleUser.fullName() != null && !googleUser.fullName().isBlank()) {
            user.setFullName(googleUser.fullName());
        }
        if (googleUser.profilePictureUrl() != null) {
            user.setProfileImageUrl(googleUser.profilePictureUrl());
            if (user.getUserProfile() != null) {
                user.getUserProfile().setProfilePictureUrl(googleUser.profilePictureUrl());
            }
        }
    }
}
