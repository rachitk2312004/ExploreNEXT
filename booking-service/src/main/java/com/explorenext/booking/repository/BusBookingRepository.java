package com.explorenext.booking.repository;

import com.explorenext.booking.entity.BusBooking;
import com.explorenext.booking.enums.BusBookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BusBookingRepository extends JpaRepository<BusBooking, UUID> {
    Optional<BusBooking> findByIdAndDeletedFalse(UUID id);
    Page<BusBooking> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Optional<BusBooking> findByIdAndUserIdAndDeletedFalse(UUID id, UUID userId);

    List<BusBooking> findByPartnerIdAndDeletedFalse(UUID partnerId);

    List<BusBooking> findByTrip_IdAndDeletedFalse(UUID tripId);

    List<BusBooking> findByOperator_IdAndDeletedFalse(UUID operatorId);

    long countByTrip_IdAndStatusInAndDeletedFalse(UUID tripId, List<BusBookingStatus> statuses);

    boolean existsByUserIdAndOperator_IdAndStatusAndDeletedFalse(UUID userId, UUID operatorId, BusBookingStatus status);
}
