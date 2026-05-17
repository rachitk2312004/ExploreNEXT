package com.explorenext.auth.service;

import com.explorenext.auth.dto.request.SubscriptionUpdateRequest;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.entity.Role;
import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserRole;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.mapper.UserMapper;
import com.explorenext.auth.repository.RoleRepository;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final RoleRepository roleRepository;
    private final UserMapper userMapper;

    @Transactional(readOnly = true)
    public UserResponse getSubscription(UUID userId) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse upgradeToPremium(UUID userId, Instant expiryDate) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));

        Subscription subscription = subscriptionRepository.findByUserAndDeletedFalse(user)
                .orElseGet(() -> {
                    Subscription s = Subscription.builder().user(user).build();
                    user.setSubscription(s);
                    return s;
                });

        subscription.setType(SubscriptionType.PREMIUM);
        subscription.setActive(true);
        subscription.setStartDate(Instant.now());
        subscription.setExpiryDate(expiryDate);

        upgradeUserRole(user);
        subscriptionRepository.save(subscription);
        userRepository.save(user);
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse updateSubscription(UUID userId, SubscriptionUpdateRequest request) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));

        Subscription subscription = subscriptionRepository.findByUserAndDeletedFalse(user)
                .orElseThrow(() -> new AuthException("Subscription not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));

        subscription.setType(request.getType());
        subscription.setExpiryDate(request.getExpiryDate());
        subscription.setActive(true);

        if (request.getType() == SubscriptionType.PREMIUM) {
            upgradeUserRole(user);
        } else {
            downgradeUserRole(user);
        }

        subscriptionRepository.save(subscription);
        return userMapper.toResponse(user);
    }

    private void upgradeUserRole(User user) {
        boolean hasSubscribedRole = user.getUserRoles().stream()
                .anyMatch(ur -> ur.getRole().getName() == RoleName.SUBSCRIBED_USER);
        if (!hasSubscribedRole) {
            Role subscribedRole = roleRepository.findByNameAndDeletedFalse(RoleName.SUBSCRIBED_USER)
                    .orElseThrow();
            user.getUserRoles().add(UserRole.builder().user(user).role(subscribedRole).build());
            user.getUserRoles().removeIf(ur -> ur.getRole().getName() == RoleName.USER);
        }
    }

    private void downgradeUserRole(User user) {
        boolean hasUserRole = user.getUserRoles().stream()
                .anyMatch(ur -> ur.getRole().getName() == RoleName.USER);
        user.getUserRoles().removeIf(ur -> ur.getRole().getName() == RoleName.SUBSCRIBED_USER);
        if (!hasUserRole) {
            Role userRole = roleRepository.findByNameAndDeletedFalse(RoleName.USER)
                    .orElseThrow();
            user.getUserRoles().add(UserRole.builder().user(user).role(userRole).build());
        }
    }
}
