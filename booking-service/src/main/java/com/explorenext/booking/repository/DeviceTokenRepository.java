package com.explorenext.booking.repository;

import com.explorenext.booking.entity.DeviceToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, UUID> {
    Optional<DeviceToken> findByUserIdAndDeviceIdAndDeletedFalse(UUID userId, String deviceId);

    List<DeviceToken> findByUserIdAndDeletedFalse(UUID userId);

    List<DeviceToken> findByUserIdAndDeletedFalseOrderByLastSeenAtDesc(UUID userId);
}
