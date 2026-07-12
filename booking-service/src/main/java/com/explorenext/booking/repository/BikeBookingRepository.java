package com.explorenext.booking.repository;

import com.explorenext.booking.entity.BikeBooking;
import com.explorenext.booking.enums.BikeBookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BikeBookingRepository extends JpaRepository<BikeBooking, UUID> {
    Optional<BikeBooking> findByIdAndDeletedFalse(UUID id);
    Page<BikeBooking> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    Optional<BikeBooking> findByIdAndUserIdAndDeletedFalse(UUID id, UUID userId);
    List<BikeBooking> findByPartnerIdAndDeletedFalse(UUID partnerId);
    List<BikeBooking> findByOperator_IdAndDeletedFalse(UUID operatorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BikeBooking b WHERE b.bike.id = :bikeId AND b.deleted = false")
    List<BikeBooking> findByBikeIdForUpdate(@Param("bikeId") UUID bikeId);

    @Query("""
            SELECT b FROM BikeBooking b WHERE b.bike.id = :bikeId AND b.deleted = false
            AND b.status IN :statuses AND b.pickupAt < :windowEnd AND b.returnAt > :windowStart
            AND (:excludeId IS NULL OR b.id <> :excludeId)
            """)
    List<BikeBooking> findConflicts(@Param("bikeId") UUID bikeId,
                                    @Param("windowStart") Instant windowStart,
                                    @Param("windowEnd") Instant windowEnd,
                                    @Param("statuses") List<BikeBookingStatus> statuses,
                                    @Param("excludeId") UUID excludeId);

    boolean existsByUserIdAndOperator_IdAndStatusAndDeletedFalse(UUID userId, UUID operatorId, BikeBookingStatus status);

    @Query("""
            SELECT b FROM BikeBooking b
            WHERE b.deleted = false AND b.partnerId = :partnerId
              AND b.pickupAt < :windowEnd AND b.returnAt > :windowStart
            """)
    List<BikeBooking> findPartnerOverlapping(@Param("partnerId") UUID partnerId,
                                             @Param("windowStart") Instant windowStart,
                                             @Param("windowEnd") Instant windowEnd);
}
