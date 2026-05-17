package com.explorenext.trip.repository;

import com.explorenext.trip.entity.EmergencyLocation;
import com.explorenext.trip.enums.EmergencyLocationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EmergencyLocationRepository extends JpaRepository<EmergencyLocation, UUID> {
    List<EmergencyLocation> findByTripIdAndDeletedFalse(UUID tripId);

    List<EmergencyLocation> findByTripIdAndLocationTypeAndDeletedFalse(UUID tripId, EmergencyLocationType type);
}
