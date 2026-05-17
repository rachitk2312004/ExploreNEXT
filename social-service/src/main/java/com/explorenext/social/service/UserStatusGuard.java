package com.explorenext.social.service;

import com.explorenext.social.entity.UserStatus;
import com.explorenext.social.enums.UserAccountStatus;
import com.explorenext.social.exception.SocialException;
import com.explorenext.social.repository.UserStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UserStatusGuard {
    private final UserStatusRepository userStatusRepository;

    public void ensureActive(UUID userId) {
        userStatusRepository.findByUserIdAndDeletedFalse(userId).ifPresent(status -> {
            if (status.getStatus() == UserAccountStatus.BANNED) {
                throw new SocialException("Account banned", HttpStatus.FORBIDDEN);
            }
            if (status.getStatus() == UserAccountStatus.SUSPENDED) {
                if (status.getSuspendedUntil() == null || status.getSuspendedUntil().isAfter(Instant.now())) {
                    throw new SocialException("Account suspended", HttpStatus.FORBIDDEN);
                }
            }
        });
    }

    public UserStatus getOrDefault(UUID userId) {
        return userStatusRepository.findByUserIdAndDeletedFalse(userId)
                .orElse(UserStatus.builder().userId(userId).status(UserAccountStatus.ACTIVE).build());
    }
}
