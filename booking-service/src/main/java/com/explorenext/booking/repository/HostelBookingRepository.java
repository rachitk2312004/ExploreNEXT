package com.explorenext.booking.repository;

import com.explorenext.booking.entity.HostelBooking;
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

public interface HostelBookingRepository extends JpaRepository<HostelBooking, UUID> {
    Optional<HostelBooking> findByIdAndDeletedFalse(UUID id);

    Page<HostelBooking> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<HostelBooking> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId, Pageable pageable);

    Page<HostelBooking> findByHostelIdAndDeletedFalseOrderByCreatedAtDesc(UUID hostelId, Pageable pageable);

    List<HostelBooking> findByPartnerIdAndDeletedFalse(UUID partnerId);

    boolean existsByUserIdAndHostelIdAndStatusAndDeletedFalse(UUID userId, UUID hostelId, HotelBookingStatus status);

    List<HostelBooking> findByStatusAndHoldExpiresAtBeforeAndDeletedFalse(HotelBookingStatus status, Instant before);

    /** Active overlapping bookings for a private room, used by the inventory engine. */
    @Query("""
            SELECT b FROM HostelBooking b
            WHERE b.deleted = false AND b.privateRoomId = :roomId
              AND b.status IN (com.explorenext.booking.enums.HotelBookingStatus.PENDING,
                               com.explorenext.booking.enums.HotelBookingStatus.CONFIRMED,
                               com.explorenext.booking.enums.HotelBookingStatus.CHECKED_IN)
              AND b.checkIn < :checkOut AND b.checkOut > :checkIn
            """)
    List<HostelBooking> findActiveOverlappingPrivateRoom(@Param("roomId") UUID roomId,
                                                         @Param("checkIn") LocalDate checkIn,
                                                         @Param("checkOut") LocalDate checkOut);

    @Query("""
            SELECT (COUNT(b) > 0) FROM HostelBooking b
            WHERE b.deleted = false AND b.userId = :userId AND b.privateRoomId = :roomId
              AND b.checkIn = :checkIn AND b.checkOut = :checkOut AND b.status IN :statuses
            """)
    boolean existsActiveForGuestPrivateRoom(@Param("userId") UUID userId,
                                            @Param("roomId") UUID roomId,
                                            @Param("checkIn") LocalDate checkIn,
                                            @Param("checkOut") LocalDate checkOut,
                                            @Param("statuses") List<HotelBookingStatus> statuses);

    long countByHostelIdAndStatusAndDeletedFalse(UUID hostelId, HotelBookingStatus status);

    long countByHostelIdAndDeletedFalse(UUID hostelId);

    @Query("""
            SELECT b FROM HostelBooking b
            WHERE b.deleted = false AND b.partnerId = :partnerId
              AND b.checkIn < :to AND b.checkOut > :from
            """)
    List<HostelBooking> findPartnerOverlapping(@Param("partnerId") UUID partnerId,
                                               @Param("from") LocalDate from,
                                               @Param("to") LocalDate to);
}
