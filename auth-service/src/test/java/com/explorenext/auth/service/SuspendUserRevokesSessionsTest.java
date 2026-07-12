package com.explorenext.auth.service;

import com.explorenext.auth.entity.User;
import com.explorenext.auth.mapper.UserMapper;
import com.explorenext.auth.repository.PartnerProfileRepository;
import com.explorenext.auth.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SuspendUserRevokesSessionsTest {

    @Mock PartnerProfileRepository partnerProfileRepository;
    @Mock UserRepository userRepository;
    @Mock UserMapper userMapper;
    @Mock SubscriptionService subscriptionService;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthService authService;

    @Test
    void suspendUser_revokesAllSessions() {
        AdminService adminService = new AdminService(
                partnerProfileRepository, userRepository, userMapper,
                subscriptionService, passwordEncoder, authService);

        UUID userId = UUID.randomUUID();
        User user = User.builder().email("u@example.com").active(true).build();
        user.setId(userId);
        when(userRepository.findByIdWithRoles(userId)).thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(null);

        adminService.suspendUser(userId, true);

        verify(authService).logoutAllDevices(eq(userId));
    }
}
