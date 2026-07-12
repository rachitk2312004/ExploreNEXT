package com.explorenext.booking.repository;

import com.explorenext.booking.entity.CarBooking;
import com.explorenext.booking.enums.CarBookingStatus;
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

public interface CarBookingRepository extends JpaRepository<CarBooking, UUID> {
    Optional<CarBooking> findByIdAndDeletedFalse(UUID id);
    Page<CarBooking> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    Optional<CarBooking> findByIdAndUserIdAndDeletedFalse(UUID id, UUID userId);
    List<CarBooking> findByPartnerIdAndDeletedFalse(UUID partnerId);
    List<CarBooking> findByOperator_IdAndDeletedFalse(UUID operatorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM CarBooking b WHERE b.car.id = :carId AND b.deleted = false")
    List<CarBooking> findByCarIdForUpdate(@Param("carId") UUID carId);

    @Query("""
            SELECT b FROM CarBooking b WHERE b.car.id = :carId AND b.deleted = false
            AND b.status IN :statuses AND b.pickupAt < :windowEnd AND b.returnAt > :windowStart
            AND (:excludeId IS NULL OR b.id <> :excludeId)
            """)
    List<CarBooking> findConflicts(@Param("carId") UUID carId,
                                   @Param("windowStart") Instant windowStart,
                                   @Param("windowEnd") Instant windowEnd,
                                   @Param("statuses") List<CarBookingStatus> statuses,
                                   @Param("excludeId") UUID excludeId);

    boolean existsByUserIdAndOperator_IdAndStatusAndDeletedFalse(UUID userId, UUID operatorId, CarBookingStatus status);

    @Query("""
            SELECT b FROM CarBooking b
            WHERE b.deleted = false AND b.partnerId = :partnerId
              AND b.pickupAt < :windowEnd AND b.returnAt > :windowStart
            """)
    List<CarBooking> findPartnerOverlapping(@Param("partnerId") UUID partnerId,
                                            @Param("windowStart") Instant windowStart,
                                            @Param("windowEnd") Instant windowEnd);
}
