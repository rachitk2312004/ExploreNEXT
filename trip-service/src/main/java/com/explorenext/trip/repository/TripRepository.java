package com.explorenext.trip.repository;

import com.explorenext.trip.entity.Trip;
import com.explorenext.trip.enums.TripStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TripRepository extends JpaRepository<Trip, UUID> {
    Page<Trip> findByOwnerUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID ownerUserId, Pageable pageable);

    Page<Trip> findByOwnerUserIdAndStatusInAndDeletedFalseOrderByUpdatedAtDesc(
            UUID ownerUserId, java.util.Collection<TripStatus> statuses, Pageable pageable);

    Optional<Trip> findByIdAndOwnerUserIdAndDeletedFalse(UUID id, UUID ownerUserId);

    Optional<Trip> findByShareTokenAndDeletedFalse(String shareToken);
}
