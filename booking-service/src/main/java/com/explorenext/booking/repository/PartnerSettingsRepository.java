package com.explorenext.booking.repository;

import com.explorenext.booking.entity.PartnerSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PartnerSettingsRepository extends JpaRepository<PartnerSettings, UUID> {
    Optional<PartnerSettings> findByPartnerIdAndDeletedFalse(UUID partnerId);
}
