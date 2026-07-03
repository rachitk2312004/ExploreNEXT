package com.explorenext.booking.repository;

import com.explorenext.booking.entity.SeasonalPricing;
import com.explorenext.booking.enums.AccommodationUnitType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SeasonalPricingRepository extends JpaRepository<SeasonalPricing, UUID> {
    List<SeasonalPricing> findByUnitTypeAndUnitIdAndDeletedFalse(AccommodationUnitType unitType, UUID unitId);
    Optional<SeasonalPricing> findByIdAndDeletedFalse(UUID id);
}
