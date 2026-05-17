package com.explorenext.trip.repository;

import com.explorenext.trip.entity.TripRoute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TripRouteRepository extends JpaRepository<TripRoute, UUID> {
    List<TripRoute> findByTripIdAndDeletedFalseOrderByDayNumberAsc(UUID tripId);

    void deleteByTripId(UUID tripId);
}
