package com.explorenext.trip.service;

import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.dto.response.WeatherResponse;
import com.explorenext.trip.entity.Trip;
import com.explorenext.trip.entity.TripWeather;
import com.explorenext.trip.exception.TripException;
import com.explorenext.trip.integration.OpenWeatherClient;
import com.explorenext.trip.repository.TripRepository;
import com.explorenext.trip.repository.TripWeatherRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WeatherIntelligenceService {
    private final TripRepository tripRepository;
    private final TripWeatherRepository weatherRepository;
    private final OpenWeatherClient openWeatherClient;
    private final TripMapper tripMapper;
    private final AppProperties appProperties;
    private final Environment environment;

    @PostConstruct
    void validateProdWeatherConfig() {
        if (!Arrays.asList(environment.getActiveProfiles()).contains("prod")) {
            return;
        }
        String key = appProperties.getOpenWeatherApiKey();
        if (key == null || key.isBlank()) {
            log.warn("OPENWEATHER_API_KEY missing in production — weather endpoints return WEATHER_UNAVAILABLE");
        } else {
            log.info("Weather provider: OpenWeatherMap (API key configured)");
        }
    }

    @Transactional
    public List<WeatherResponse> refresh(UUID tripId, UUID ownerId) {
        Trip trip = loadTrip(tripId, ownerId);
        if (trip.getDestinationLat() == null || trip.getDestinationLng() == null) {
            throw new TripException(
                    "Trip destination coordinates are required for weather",
                    HttpStatus.BAD_REQUEST,
                    "WEATHER_LOCATION_REQUIRED");
        }
        double lat = trip.getDestinationLat();
        double lng = trip.getDestinationLng();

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
