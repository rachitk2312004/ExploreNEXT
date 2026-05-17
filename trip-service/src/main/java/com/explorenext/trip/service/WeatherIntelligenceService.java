package com.explorenext.trip.service;

import com.explorenext.trip.dto.response.WeatherResponse;
import com.explorenext.trip.entity.Trip;
import com.explorenext.trip.entity.TripWeather;
import com.explorenext.trip.exception.TripException;
import com.explorenext.trip.integration.OpenWeatherClient;
import com.explorenext.trip.repository.TripRepository;
import com.explorenext.trip.repository.TripWeatherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WeatherIntelligenceService {
    private final TripRepository tripRepository;
    private final TripWeatherRepository weatherRepository;
    private final OpenWeatherClient openWeatherClient;
    private final TripMapper tripMapper;

    @Transactional
    public List<WeatherResponse> refresh(UUID tripId, UUID ownerId) {
        Trip trip = loadTrip(tripId, ownerId);
        double lat = trip.getDestinationLat() != null ? trip.getDestinationLat() : 28.6139;
        double lng = trip.getDestinationLng() != null ? trip.getDestinationLng() : 77.2090;

        weatherRepository.deleteByTripId(trip.getId());
        trip.getWeatherForecasts().clear();

        var forecast = openWeatherClient.fetchForecast(lat, lng, trip.getStartDate(), trip.getEndDate());
        for (var day : forecast) {
            TripWeather w = TripWeather.builder()
                    .trip(trip)
                    .forecastDate(day.date())
                    .tempMin(day.tempMin())
                    .tempMax(day.tempMax())
                    .description(day.description())
                    .humidity(day.humidity())
                    .alertType(day.alertType())
                    .alertMessage(day.alertMessage())
                    .rawJson(day.rawJson())
                    .build();
            trip.getWeatherForecasts().add(w);
        }
        weatherRepository.saveAll(trip.getWeatherForecasts());
        tripRepository.save(trip);
        return tripMapper.toWeatherList(trip.getId());
    }

    @Transactional(readOnly = true)
    public List<WeatherResponse> getForecast(UUID tripId, UUID ownerId) {
        Trip trip = loadTrip(tripId, ownerId);
        var list = tripMapper.toWeatherList(trip.getId());
        if (list.isEmpty()) {
            return refresh(tripId, ownerId);
        }
        return list;
    }

    private Trip loadTrip(UUID tripId, UUID ownerId) {
        return tripRepository.findByIdAndOwnerUserIdAndDeletedFalse(tripId, ownerId)
                .orElseThrow(() -> new TripException("Trip not found", HttpStatus.NOT_FOUND));
    }
}
