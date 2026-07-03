package com.explorenext.booking.repository;

import com.explorenext.booking.entity.HotelRoomAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HotelRoomAvailabilityRepository extends JpaRepository<HotelRoomAvailability, UUID> {
    Optional<HotelRoomAvailability> findByRoomIdAndDateAndDeletedFalse(UUID roomId, LocalDate date);
    List<HotelRoomAvailability> findByRoomIdAndDateBetweenAndDeletedFalse(UUID roomId, LocalDate start, LocalDate end);
}
