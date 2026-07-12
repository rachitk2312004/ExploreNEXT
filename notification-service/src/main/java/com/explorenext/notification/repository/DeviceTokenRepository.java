package com.explorenext.notification.repository;

import com.explorenext.notification.entity.DeviceToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, UUID> {
    Optional<DeviceToken> findByUserIdAndDeviceIdAndDeletedFalse(UUID userId, String deviceId);

    Optional<DeviceToken> findByDeviceIdAndDeletedFalse(String deviceId);

    List<DeviceToken> findByUserIdAndDeletedFalseOrderByLastSeenAtDesc(UUID userId);

    List<DeviceToken> findByUserIdAndDeletedFalse(UUID userId);

    Optional<DeviceToken> findByExpoPushTokenAndDeletedFalse(String expoPushToken);
}
