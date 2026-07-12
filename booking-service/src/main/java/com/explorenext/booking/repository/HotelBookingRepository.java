package com.explorenext.booking.repository;

import com.explorenext.booking.entity.HotelBooking;
import com.explorenext.booking.enums.HotelBookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HotelBookingRepository extends JpaRepository<HotelBooking, UUID> {
    Optional<HotelBooking> findByIdAndDeletedFalse(UUID id);

    Page<HotelBooking> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<HotelBooking> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId, Pageable pageable);

    Page<HotelBooking> findByHotelIdAndDeletedFalseOrderByCreatedAtDesc(UUID hotelId, Pageable pageable);

    List<HotelBooking> findByPartnerIdAndStatusInAndDeletedFalse(UUID partnerId, List<HotelBookingStatus> statuses);

    List<HotelBooking> findByPartnerIdAndDeletedFalse(UUID partnerId);

    boolean existsByUserIdAndHotelIdAndStatusAndDeletedFalse(UUID userId, UUID hotelId, HotelBookingStatus status);

    List<HotelBooking> findByHotelIdAndStatusInAndDeletedFalse(UUID hotelId, List<HotelBookingStatus> statuses);

    /** Active overlapping bookings for a room, used by the inventory engine. */
    @Query("""
            SELECT b FROM HotelBooking b
            WHERE b.deleted = false AND b.roomId = :roomId
              AND b.status IN (com.explorenext.booking.enums.HotelBookingStatus.PENDING,
                               com.explorenext.booking.enums.HotelBookingStatus.CONFIRMED,
                               com.explorenext.booking.enums.HotelBookingStatus.CHECKED_IN)
              AND b.checkIn < :checkOut AND b.checkOut > :checkIn
            """)
    List<HotelBooking> findActiveOverlapping(@Param("roomId") UUID roomId,
                                             @Param("checkIn") LocalDate checkIn,
                                             @Param("checkOut") LocalDate checkOut);

    List<HotelBooking> findByStatusAndHoldExpiresAtBeforeAndDeletedFalse(HotelBookingStatus status, java.time.Instant before);

    @Query("""
            SELECT (COUNT(b) > 0) FROM HotelBooking b
            WHERE b.deleted = false AND b.userId = :userId AND b.roomId = :roomId
              AND b.checkIn = :checkIn AND b.checkOut = :checkOut AND b.status IN :statuses
            """)
    boolean existsActiveForGuest(@Param("userId") UUID userId,
                                 @Param("roomId") UUID roomId,
                                 @Param("checkIn") LocalDate checkIn,
                                 @Param("checkOut") LocalDate checkOut,
                                 @Param("statuses") List<HotelBookingStatus> statuses);

    @Query("""
            SELECT COALESCE(SUM(b.totalAmount), 0) FROM HotelBooking b
            WHERE b.deleted = false AND b.partnerId = :partnerId
              AND b.status IN (com.explorenext.booking.enums.HotelBookingStatus.CONFIRMED,
                               com.explorenext.booking.enums.HotelBookingStatus.CHECKED_IN,
                               com.explorenext.booking.enums.HotelBookingStatus.CHECKED_OUT)
            """)
    BigDecimal sumRevenueForPartner(@Param("partnerId") UUID partnerId);

    long countByHotelIdAndStatusAndDeletedFalse(UUID hotelId, HotelBookingStatus status);

    long countByHotelIdAndDeletedFalse(UUID hotelId);

    /** Partner calendar: bookings overlapping [from, to) on check-in/out dates. */
    @Query("""
            SELECT b FROM HotelBooking b
            WHERE b.deleted = false AND b.partnerId = :partnerId
              AND b.checkIn < :to AND b.checkOut > :from
            """)
    List<HotelBooking> findPartnerOverlapping(@Param("partnerId") UUID partnerId,
                                              @Param("from") LocalDate from,
                                              @Param("to") LocalDate to);
}
