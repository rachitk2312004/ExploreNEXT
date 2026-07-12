package com.explorenext.notification.service;

import com.explorenext.notification.dto.request.DeviceRegisterRequest;
import com.explorenext.notification.dto.response.DeviceTokenResponse;
import com.explorenext.notification.entity.DeviceToken;
import com.explorenext.notification.exception.NotificationException;
import com.explorenext.notification.repository.DeviceTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeviceTokenService {
    private final DeviceTokenRepository repository;

    @Transactional
    public DeviceTokenResponse register(UUID userId, DeviceRegisterRequest req) {
        validateExpoToken(req.getExpoPushToken());
        // Same physical Expo token must not stay active for another user.
        repository.findByExpoPushTokenAndDeletedFalse(req.getExpoPushToken()).ifPresent(existing -> {
            if (!existing.getUserId().equals(userId)) {
                existing.setDeleted(true);
                existing.setDeletedAt(Instant.now());
                repository.save(existing);
            }
        });
        DeviceToken token = repository.findByUserIdAndDeviceIdAndDeletedFalse(userId, req.getDeviceId())
                .orElseGet(() -> DeviceToken.builder()
                        .userId(userId)
                        .deviceId(req.getDeviceId())
                        .build());
        token.setPlatform(req.getPlatform().toUpperCase());
        token.setExpoPushToken(req.getExpoPushToken());
        token.setAppVersion(req.getAppVersion());
        token.setTimezone(req.getTimezone());
        token.setLastSeenAt(Instant.now());
        return toResponse(repository.save(token));
    }

    @Transactional
    public int revokeAllForUser(UUID userId) {
        List<DeviceToken> tokens = repository.findByUserIdAndDeletedFalseOrderByLastSeenAtDesc(userId);
        Instant now = Instant.now();
        for (DeviceToken t : tokens) {
            t.setDeleted(true);
            t.setDeletedAt(now);
        }
        repository.saveAll(tokens);
        return tokens.size();
    }

    @Transactional(readOnly = true)
    public List<DeviceTokenResponse> listForUser(UUID userId) {
        return repository.findByUserIdAndDeletedFalseOrderByLastSeenAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void unregister(UUID userId, String deviceId) {
        if (deviceId == null || deviceId.isBlank()) {
            return;
        }
        Optional<DeviceToken> found = repository.findByUserIdAndDeviceIdAndDeletedFalse(userId, deviceId);
        if (found.isEmpty()) {
            // Do not leak existence of other users' devices via deviceId-only lookup.
            repository.findByDeviceIdAndDeletedFalse(deviceId).ifPresent(token -> {
                if (!token.getUserId().equals(userId)) {
                    throw new NotificationException("Forbidden", HttpStatus.FORBIDDEN, "FORBIDDEN");
                }
            });
            return;
        }
        DeviceToken token = found.get();
        token.setDeleted(true);
        token.setDeletedAt(Instant.now());
        repository.save(token);
    }

    @Transactional
    public void softDeleteByExpoToken(String expoPushToken) {
        repository.findByExpoPushTokenAndDeletedFalse(expoPushToken).ifPresent(t -> {
            t.setDeleted(true);
            t.setDeletedAt(Instant.now());
            repository.save(t);
        });
    }

    public static void validateExpoToken(String token) {
        if (token == null
                || !(token.startsWith("ExponentPushToken[") || token.startsWith("ExpoPushToken["))
                || !token.endsWith("]")) {
            throw new NotificationException(
                    "Invalid Expo push token format",
                    HttpStatus.BAD_REQUEST,
                    "INVALID_EXPO_TOKEN");
        }
    }

    private DeviceTokenResponse toResponse(DeviceToken t) {
        return DeviceTokenResponse.builder()
                .id(t.getId())
                .platform(t.getPlatform())
                .deviceId(t.getDeviceId())
                .expoPushToken(t.getExpoPushToken())
                .appVersion(t.getAppVersion())
                .timezone(t.getTimezone())
                .lastSeenAt(t.getLastSeenAt())
                .build();
    }
}
