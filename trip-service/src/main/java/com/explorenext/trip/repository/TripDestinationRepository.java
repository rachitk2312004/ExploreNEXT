package com.explorenext.trip.repository;

import com.explorenext.trip.entity.TripDestination;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TripDestinationRepository extends JpaRepository<TripDestination, UUID> {
    Optional<TripDestination> findByTripIdAndDeletedFalse(UUID tripId);
}
