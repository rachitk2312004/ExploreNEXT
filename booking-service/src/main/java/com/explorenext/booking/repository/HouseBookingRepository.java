package com.explorenext.booking.repository;

import com.explorenext.booking.entity.HouseBooking;
import com.explorenext.booking.enums.HotelBookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseBookingRepository extends JpaRepository<HouseBooking, UUID> {
    Optional<HouseBooking> findByIdAndDeletedFalse(UUID id);

    Page<HouseBooking> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<HouseBooking> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId, Pageable pageable);

    Page<HouseBooking> findByHouseIdAndDeletedFalseOrderByCreatedAtDesc(UUID houseId, Pageable pageable);

    List<HouseBooking> findByPartnerIdAndDeletedFalse(UUID partnerId);

    boolean existsByUserIdAndHouseIdAndStatusAndDeletedFalse(UUID userId, UUID houseId, HotelBookingStatus status);

    List<HouseBooking> findByStatusAndHoldExpiresAtBeforeAndDeletedFalse(HotelBookingStatus status, Instant before);

    /** Active overlapping bookings for a house, used as a defensive double-booking guard. */
    @Query("""
            SELECT b FROM HouseBooking b
            WHERE b.deleted = false AND b.houseId = :houseId
              AND b.status IN (com.explorenext.booking.enums.HotelBookingStatus.PENDING,
                               com.explorenext.booking.enums.HotelBookingStatus.CONFIRMED,
                               com.explorenext.booking.enums.HotelBookingStatus.CHECKED_IN)
              AND b.checkIn < :checkOut AND b.checkOut > :checkIn
            """)
    List<HouseBooking> findActiveOverlapping(@Param("houseId") UUID houseId,
                                             @Param("checkIn") LocalDate checkIn,
                                             @Param("checkOut") LocalDate checkOut);

    long countByHouseIdAndStatusAndDeletedFalse(UUID houseId, HotelBookingStatus status);

    long countByHouseIdAndDeletedFalse(UUID houseId);

    @Query("""
            SELECT b FROM HouseBooking b
            WHERE b.deleted = false AND b.partnerId = :partnerId
              AND b.checkIn < :to AND b.checkOut > :from
            """)
    List<HouseBooking> findPartnerOverlapping(@Param("partnerId") UUID partnerId,
                                              @Param("from") LocalDate from,
                                              @Param("to") LocalDate to);
}
