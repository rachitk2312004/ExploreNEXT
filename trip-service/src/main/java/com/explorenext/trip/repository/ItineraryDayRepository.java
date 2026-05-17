package com.explorenext.trip.repository;

import com.explorenext.trip.entity.ItineraryDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ItineraryDayRepository extends JpaRepository<ItineraryDay, UUID> {
    List<ItineraryDay> findByTripIdAndDeletedFalseOrderByDayNumberAsc(UUID tripId);

    void deleteByTripId(UUID tripId);
}
