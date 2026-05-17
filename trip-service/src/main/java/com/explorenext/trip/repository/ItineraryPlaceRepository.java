package com.explorenext.trip.repository;

import com.explorenext.trip.entity.ItineraryPlace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ItineraryPlaceRepository extends JpaRepository<ItineraryPlace, UUID> {

    @Query("""
            SELECT p FROM ItineraryPlace p
            JOIN p.itineraryDay d
            WHERE p.id = :placeId AND d.trip.id = :tripId AND p.deleted = false
            """)
    Optional<ItineraryPlace> findByIdAndTripId(@Param("placeId") UUID placeId, @Param("tripId") UUID tripId);
}
