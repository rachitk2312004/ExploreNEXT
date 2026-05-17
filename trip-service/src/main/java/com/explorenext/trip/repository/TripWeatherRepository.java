package com.explorenext.trip.repository;

import com.explorenext.trip.entity.TripWeather;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TripWeatherRepository extends JpaRepository<TripWeather, UUID> {
    List<TripWeather> findByTripIdAndDeletedFalseOrderByForecastDateAsc(UUID tripId);

    void deleteByTripId(UUID tripId);
}
