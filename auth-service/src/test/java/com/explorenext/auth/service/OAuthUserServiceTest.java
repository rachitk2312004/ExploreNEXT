package com.explorenext.auth.service;

import com.explorenext.auth.dto.oauth.GoogleUserInfo;
import com.explorenext.auth.entity.Role;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.AuthProvider;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.repository.RoleRepository;
import com.explorenext.auth.repository.SocialAccountRepository;
import com.explorenext.auth.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OAuthUserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private SocialAccountRepository socialAccountRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private OAuthUserService oAuthUserService;

    @Test
    void resolveGoogleUser_linksExistingLocalAccountByEmail() {
        GoogleUserInfo googleUser = GoogleUserInfo.builder()
                .googleId("google-sub-123")
                .email("local@example.com")
                .fullName("Local User")
                .profilePictureUrl("https://photo.url")
                .emailVerified(true)
                .build();

        User existing = User.builder()
                .email("local@example.com")
                .authProvider(AuthProvider.LOCAL)
                .passwordHash("hash")
                .phoneNumber("9876543210")
                .userRoles(new HashSet<>())
                .socialAccounts(new HashSet<>())
                .build();

        when(socialAccountRepository.findByProviderAndProviderUserIdWithUser(any(), anyString()))
                .thenReturn(Optional.empty());
        when(userRepository.findByProviderIdWithRoles(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByAuthProviderAndProviderIdWithRoles(any(), anyString()))
                .thenReturn(Optional.empty());
        when(userRepository.findByEmailWithRoles("local@example.com")).thenReturn(Optional.of(existing));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        User result = oAuthUserService.resolveGoogleUser(googleUser);

        assertEquals("google-sub-123", result.getProviderId());
        assertTrue(result.isEmailVerified());
        assertEquals(1, result.getSocialAccounts().size());
    }

    @Test
    void resolveGoogleUser_preservesSuspendedActiveFlag() {
        GoogleUserInfo googleUser = GoogleUserInfo.builder()
                .googleId("google-sub-999")
                .email("suspended@example.com")
                .fullName("Suspended User")
                .emailVerified(true)
                .build();

        User existing = User.builder()
                .email("suspended@example.com")
                .authProvider(AuthProvider.LOCAL)
                .passwordHash("hash")
                .phoneNumber("9876543210")
                .active(false)
                .emailVerified(false)
                .userRoles(new HashSet<>())
                .socialAccounts(new HashSet<>())
                .build();

        when(socialAccountRepository.findByProviderAndProviderUserIdWithUser(any(), anyString()))
                .thenReturn(Optional.empty());
        when(userRepository.findByProviderIdWithRoles(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByAuthProviderAndProviderIdWithRoles(any(), anyString()))
                .thenReturn(Optional.empty());
        when(userRepository.findByEmailWithRoles("suspended@example.com")).thenReturn(Optional.of(existing));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        User result = oAuthUserService.resolveGoogleUser(googleUser);

        assertEquals("google-sub-999", result.getProviderId());
        assertTrue(result.isEmailVerified());
        org.junit.jupiter.api.Assertions.assertFalse(result.isActive());
    }

    @Test
    void resolveGoogleUser_createsNewGoogleAccount() {
        GoogleUserInfo googleUser = GoogleUserInfo.builder()
                .googleId("google-new-456")
                .email("new@example.com")
                .fullName("New Google User")
                .emailVerified(true)
                .build();

        when(socialAccountRepository.findByProviderAndProviderUserIdWithUser(any(), anyString()))
                .thenReturn(Optional.empty());
        when(userRepository.findByProviderIdWithRoles(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByAuthProviderAndProviderIdWithRoles(any(), anyString()))
                .thenReturn(Optional.empty());
        when(userRepository.findByEmailWithRoles(anyString())).thenReturn(Optional.empty());
        when(roleRepository.findByNameAndDeletedFalse(RoleName.USER))
                .thenReturn(Optional.of(Role.builder().name(RoleName.USER).build()));
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        User result = oAuthUserService.resolveGoogleUser(googleUser);

        assertEquals(AuthProvider.GOOGLE, result.getAuthProvider());
        assertEquals("google-new-456", result.getProviderId());
        assertTrue(result.isEmailVerified());
        assertTrue(result.isActive());
    }

    @Test
    void resolveGoogleUser_rejectsUnverifiedEmail() {
        GoogleUserInfo googleUser = GoogleUserInfo.builder()
                .googleId("google-unverified")
                .email("unverified@example.com")
                .fullName("Unverified")
                .emailVerified(false)
                .build();

        AuthException ex = org.junit.jupiter.api.Assertions.assertThrows(
                AuthException.class, () -> oAuthUserService.resolveGoogleUser(googleUser));
        assertEquals(ErrorCode.AUTHENTICATION_ERROR, ex.getErrorCode());
        org.mockito.Mockito.verify(userRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void resolveGoogleUser_rejectsMissingEmail() {
        GoogleUserInfo googleUser = GoogleUserInfo.builder()
                .googleId("google-no-email")
                .email("  ")
                .fullName("No Email")
                .emailVerified(true)
                .build();

        AuthException ex = org.junit.jupiter.api.Assertions.assertThrows(
                AuthException.class, () -> oAuthUserService.resolveGoogleUser(googleUser));
        assertEquals(ErrorCode.AUTHENTICATION_ERROR, ex.getErrorCode());
    }

    @Test
    void resolveGoogleUser_rejectsUnverifiedEvenWhenExistingAccountMatches() {
        GoogleUserInfo googleUser = GoogleUserInfo.builder()
                .googleId("google-link-unverified")
                .email("local@example.com")
                .fullName("Local User")
                .emailVerified(false)
                .build();

        AuthException ex = org.junit.jupiter.api.Assertions.assertThrows(
                AuthException.class, () -> oAuthUserService.resolveGoogleUser(googleUser));
        assertEquals(ErrorCode.AUTHENTICATION_ERROR, ex.getErrorCode());
        org.mockito.Mockito.verify(userRepository, org.mockito.Mockito.never()).findByEmailWithRoles(anyString());
        org.mockito.Mockito.verify(userRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void requireGoogleEmailVerified_rejectsNullUser() {
        AuthException ex = org.junit.jupiter.api.Assertions.assertThrows(
                AuthException.class, () -> OAuthUserService.requireGoogleEmailVerified(null));
        assertEquals(ErrorCode.AUTHENTICATION_ERROR, ex.getErrorCode());
    }
}
