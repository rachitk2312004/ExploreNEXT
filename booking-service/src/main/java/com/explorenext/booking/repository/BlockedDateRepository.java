package com.explorenext.booking.repository;

import com.explorenext.booking.entity.BlockedDate;
import com.explorenext.booking.enums.AccommodationUnitType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BlockedDateRepository extends JpaRepository<BlockedDate, UUID> {
    List<BlockedDate> findByUnitTypeAndUnitIdAndDateBetweenAndDeletedFalse(
            AccommodationUnitType unitType, UUID unitId, LocalDate start, LocalDate end);
    Optional<BlockedDate> findByUnitTypeAndUnitIdAndDateAndDeletedFalse(
            AccommodationUnitType unitType, UUID unitId, LocalDate date);
    boolean existsByUnitTypeAndUnitIdAndDateAndDeletedFalse(
            AccommodationUnitType unitType, UUID unitId, LocalDate date);
}
