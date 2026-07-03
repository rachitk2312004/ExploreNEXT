package com.explorenext.booking.repository;

import com.explorenext.booking.entity.HotelRoom;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HotelRoomRepository extends JpaRepository<HotelRoom, UUID> {
    Optional<HotelRoom> findByIdAndDeletedFalse(UUID id);
    List<HotelRoom> findByHotel_IdAndDeletedFalseOrderByCreatedAtAsc(UUID hotelId);
    List<HotelRoom> findByHotel_IdAndActiveTrueAndDeletedFalseOrderByCreatedAtAsc(UUID hotelId);
    long countByHotel_IdAndActiveTrueAndDeletedFalse(UUID hotelId);

    /** Pessimistic write lock to serialize concurrent bookings for one room type. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM HotelRoom r WHERE r.id = :id AND r.deleted = false")
    Optional<HotelRoom> findByIdForUpdate(@Param("id") UUID id);
}
