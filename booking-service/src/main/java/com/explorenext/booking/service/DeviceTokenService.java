package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.DeviceRegisterRequest;
import com.explorenext.booking.entity.DeviceToken;
import com.explorenext.booking.repository.DeviceTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeviceTokenService {
    private final DeviceTokenRepository repository;

    @Transactional
    public DeviceToken register(UUID userId, DeviceRegisterRequest req) {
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
        return repository.save(token);
    }

    @Transactional(readOnly = true)
    public List<DeviceToken> listForUser(UUID userId) {
        return repository.findByUserIdAndDeletedFalseOrderByLastSeenAtDesc(userId);
    }

    @Transactional
    public void unregister(UUID userId, String deviceId) {
        repository.findByUserIdAndDeviceIdAndDeletedFalse(userId, deviceId).ifPresent(t -> {
            t.setDeleted(true);
            t.setDeletedAt(Instant.now());
            repository.save(t);
        });
    }
}
