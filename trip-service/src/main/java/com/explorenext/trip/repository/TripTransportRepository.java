package com.explorenext.trip.repository;

import com.explorenext.trip.entity.TripTransport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TripTransportRepository extends JpaRepository<TripTransport, UUID> {
    Optional<TripTransport> findByTripIdAndDeletedFalse(UUID tripId);
}
