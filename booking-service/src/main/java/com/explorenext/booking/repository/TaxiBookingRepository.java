package com.explorenext.booking.repository;

import com.explorenext.booking.entity.TaxiBooking;
import com.explorenext.booking.enums.RideStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaxiBookingRepository extends JpaRepository<TaxiBooking, UUID> {
    Optional<TaxiBooking> findByIdAndDeletedFalse(UUID id);

    Page<TaxiBooking> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<TaxiBooking> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId, Pageable pageable);

    Page<TaxiBooking> findByOperatorIdAndDeletedFalseOrderByCreatedAtDesc(UUID operatorId, Pageable pageable);

    List<TaxiBooking> findByPartnerIdAndDeletedFalse(UUID partnerId);

    List<TaxiBooking> findByOperatorIdAndDeletedFalse(UUID operatorId);

    /** Active (resource-occupying) rides assigned to a vehicle — used for conflict checks. */
    List<TaxiBooking> findByVehicleIdAndDeletedFalseAndStatusIn(UUID vehicleId, Collection<RideStatus> statuses);

    /** Active (resource-occupying) rides assigned to a driver — used for conflict checks. */
    List<TaxiBooking> findByDriverIdAndDeletedFalseAndStatusIn(UUID driverId, Collection<RideStatus> statuses);

    List<TaxiBooking> findByStatusAndRequestExpiresAtBeforeAndDeletedFalse(RideStatus status, Instant before);

    boolean existsByUserIdAndOperatorIdAndStatusAndDeletedFalse(UUID userId, UUID operatorId, RideStatus status);

    long countByOperatorIdAndStatusAndDeletedFalse(UUID operatorId, RideStatus status);

    @Query("""
            SELECT b FROM TaxiBooking b
            WHERE b.deleted = false AND b.partnerId = :partnerId
              AND b.scheduledAt >= :windowStart AND b.scheduledAt < :windowEnd
            """)
    List<TaxiBooking> findPartnerOverlapping(@Param("partnerId") UUID partnerId,
                                             @Param("windowStart") Instant windowStart,
                                             @Param("windowEnd") Instant windowEnd);
}
