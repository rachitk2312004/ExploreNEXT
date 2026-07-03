package com.explorenext.booking.repository;

import com.explorenext.booking.entity.HouseCalendarDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseCalendarDayRepository extends JpaRepository<HouseCalendarDay, UUID> {
    Optional<HouseCalendarDay> findByHouseIdAndDateAndDeletedFalse(UUID houseId, LocalDate date);

    List<HouseCalendarDay> findByHouseIdAndDateBetweenAndDeletedFalse(UUID houseId, LocalDate start, LocalDate end);

    List<HouseCalendarDay> findByBookingIdAndDeletedFalse(UUID bookingId);
}
