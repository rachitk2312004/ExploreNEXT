package com.explorenext.auth.service;

import com.explorenext.auth.dto.request.SubscriptionUpdateRequest;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.SubscriptionStatus;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.mapper.UserMapper;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.UserRepository;
import com.explorenext.auth.subscription.SubscriptionLifecycleService;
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
    private final UserMapper userMapper;
    private final SubscriptionLifecycleService lifecycleService;

    @Transactional(readOnly = true)
    public UserResponse getSubscription(UUID userId) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        return userMapper.toResponse(user);
    }

    /** Admin-only manual subscription override (not for user self-service). */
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
            subscription.setStatus(SubscriptionStatus.ACTIVE);
            subscription.setCurrentPeriodEnd(request.getExpiryDate());
            lifecycleService.syncRoleForEntitlement(user, subscription);
        } else {
            lifecycleService.revokePremium(user, subscription);
            subscriptionRepository.save(subscription);
            return userMapper.toResponse(user);
        }

        subscriptionRepository.save(subscription);
        userRepository.save(user);
        return userMapper.toResponse(user);
    }
}
