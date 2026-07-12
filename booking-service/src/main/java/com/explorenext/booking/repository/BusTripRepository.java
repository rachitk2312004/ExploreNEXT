package com.explorenext.booking.repository;

import com.explorenext.booking.entity.BusTrip;
import com.explorenext.booking.enums.BusTripStatus;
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

public interface BusTripRepository extends JpaRepository<BusTrip, UUID> {
    List<BusTrip> findByOperator_IdAndDeletedFalseOrderByDepartureAtDesc(UUID operatorId);

    Optional<BusTrip> findByIdAndOperator_IdAndDeletedFalse(UUID id, UUID operatorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM BusTrip t WHERE t.id = :id AND t.deleted = false")
    Optional<BusTrip> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT t FROM BusTrip t JOIN t.route r
            WHERE t.deleted = false AND t.status IN :statuses
            AND LOWER(r.origin) LIKE LOWER(CONCAT('%', :origin, '%'))
            AND LOWER(r.destination) LIKE LOWER(CONCAT('%', :destination, '%'))
            AND t.departureAt >= :from AND t.departureAt < :to
            ORDER BY t.departureAt ASC
            """)
    Page<BusTrip> searchTrips(@Param("origin") String origin,
                              @Param("destination") String destination,
                              @Param("from") Instant from,
                              @Param("to") Instant to,
                              @Param("statuses") List<BusTripStatus> statuses,
                              Pageable pageable);

    @Query("""
            SELECT t FROM BusTrip t
            WHERE t.bus.id = :busId AND t.deleted = false
            AND t.status NOT IN ('CANCELLED', 'COMPLETED')
            AND t.departureAt < :windowEnd AND t.arrivalAt > :windowStart
            AND (:excludeId IS NULL OR t.id <> :excludeId)
            """)
    List<BusTrip> findBusConflicts(@Param("busId") UUID busId,
                                   @Param("windowStart") Instant windowStart,
                                   @Param("windowEnd") Instant windowEnd,
                                   @Param("excludeId") UUID excludeId);

    List<BusTrip> findByPartnerIdAndDeletedFalseOrderByDepartureAtDesc(UUID partnerId);

    @Query("""
            SELECT t FROM BusTrip t
            WHERE t.deleted = false AND t.partnerId = :partnerId
              AND t.departureAt < :windowEnd AND t.arrivalAt > :windowStart
            """)
    List<BusTrip> findPartnerOverlapping(@Param("partnerId") UUID partnerId,
                                         @Param("windowStart") Instant windowStart,
                                         @Param("windowEnd") Instant windowEnd);
}
