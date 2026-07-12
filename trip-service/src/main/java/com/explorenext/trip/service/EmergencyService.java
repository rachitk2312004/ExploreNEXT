package com.explorenext.trip.service;

import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.dto.response.EmergencyHelplineResponse;
import com.explorenext.trip.dto.response.EmergencyLocationResponse;
import com.explorenext.trip.dto.response.EmergencySearchResponse;
import com.explorenext.trip.entity.EmergencyLocation;
import com.explorenext.trip.entity.Trip;
import com.explorenext.trip.enums.EmergencyLocationType;
import com.explorenext.trip.exception.TripException;
import com.explorenext.trip.integration.GoogleMapsClient;
import com.explorenext.trip.integration.GooglePlacesClient;
import com.explorenext.trip.repository.EmergencyLocationRepository;
import com.explorenext.trip.repository.TripRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmergencyService {
    private final TripRepository tripRepository;
    private final EmergencyLocationRepository emergencyRepository;
    private final TripMapper tripMapper;
    private final GooglePlacesClient googlePlacesClient;
    private final AppProperties appProperties;

    @Transactional
    public EmergencySearchResponse findNearby(UUID tripId, UUID ownerId, EmergencyLocationType type) {
        Trip trip = tripRepository.findByIdAndOwnerUserIdAndDeletedFalse(tripId, ownerId)
                .orElseThrow(() -> new TripException("Trip not found", HttpStatus.NOT_FOUND));

        if (isProviderDisabled()) {
            throw new TripException(
                    "Emergency places search is disabled",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "EMERGENCY_PROVIDER_UNAVAILABLE");
        }

        if (trip.getDestinationLat() == null || trip.getDestinationLng() == null) {
            throw new TripException(
                    "Trip destination coordinates are required for emergency search",
                    HttpStatus.BAD_REQUEST,
                    "EMERGENCY_LOCATION_REQUIRED");
        }

        double lat = trip.getDestinationLat();
        double lng = trip.getDestinationLng();
        List<EmergencyHelplineResponse> helplines = officialHelplinesFor(trip);

        var cached = emergencyRepository.findByTripIdAndLocationTypeAndDeletedFalse(tripId, type);
        if (!cached.isEmpty() && !isCacheExpired(cached.get(0))) {
            return EmergencySearchResponse.builder()
                    .locations(cached.stream().map(tripMapper::toEmergency).toList())
                    .helplines(helplines)
                    .source("GOOGLE_PLACES")
                    .notice(phoneNotice())
                    .build();
        }

        // Drop stale / previously fabricated rows — never serve invented POIs.
        softDelete(cached);

        var places = googlePlacesClient.nearbySearch(lat, lng, type);
        if (places.isEmpty()) {
            return EmergencySearchResponse.builder()
                    .locations(List.of())
                    .helplines(helplines)
                    .source("GOOGLE_PLACES")
                    .notice("No nearby results from the places provider. Official helplines are listed below.")
                    .build();
        }

        List<EmergencyLocation> entities = places.stream()
                .map(p -> toEntity(trip, type, lat, lng, p))
                .toList();
        emergencyRepository.saveAll(entities);

        return EmergencySearchResponse.builder()
                .locations(entities.stream().map(tripMapper::toEmergency).toList())
                .helplines(helplines)
                .source("GOOGLE_PLACES")
                .notice(phoneNotice())
                .build();
    }

    public List<EmergencyHelplineResponse> helplines(UUID tripId, UUID ownerId) {
        Trip trip = tripRepository.findByIdAndOwnerUserIdAndDeletedFalse(tripId, ownerId)
                .orElseThrow(() -> new TripException("Trip not found", HttpStatus.NOT_FOUND));
        return officialHelplinesFor(trip);
    }

    private EmergencyLocation toEntity(
            Trip trip,
            EmergencyLocationType type,
            double originLat,
            double originLng,
            GooglePlacesClient.PlaceResult place) {
        double km = GoogleMapsClient.haversineKm(originLat, originLng, place.latitude(), place.longitude());
        return EmergencyLocation.builder()
                .trip(trip)
                .cacheKey(trip.getId() + ":" + type.name() + ":" + nullToEmpty(place.providerPlaceId()))
                .name(place.name())
                .locationType(type)
                .latitude(place.latitude())
                .longitude(place.longitude())
                .distanceKm(BigDecimal.valueOf(km).setScale(2, RoundingMode.HALF_UP))
                .phone(place.phone())
                .address(place.address())
                .providerPlaceId(place.providerPlaceId())
                .source(place.source())
                .build();
    }

    private void softDelete(List<EmergencyLocation> rows) {
        Instant now = Instant.now();
        for (EmergencyLocation row : rows) {
            row.setDeleted(true);
            row.setDeletedAt(now);
        }
        if (!rows.isEmpty()) {
            emergencyRepository.saveAll(rows);
        }
    }

    private boolean isCacheExpired(EmergencyLocation row) {
        int ttlHours = Math.max(1, appProperties.getEmergency().getCacheTtlHours());
        Instant created = row.getCreatedAt() != null ? row.getCreatedAt() : Instant.EPOCH;
        return created.isBefore(Instant.now().minus(ttlHours, ChronoUnit.HOURS));
    }

    private boolean isProviderDisabled() {
        String provider = appProperties.getEmergency().getProvider();
        return provider != null && "DISABLED".equalsIgnoreCase(provider.trim());
    }

    private List<EmergencyHelplineResponse> officialHelplinesFor(Trip trip) {
        String country = resolveCountryCode(trip);
        var map = appProperties.getEmergency().getHelplines();
        if (map == null || map.isEmpty()) {
            return List.of();
        }
        var list = map.getOrDefault(country, map.getOrDefault("IN", List.of()));
        return list.stream()
                .filter(h -> h.getNumber() != null && !h.getNumber().isBlank())
                .map(h -> EmergencyHelplineResponse.builder()
                        .name(h.getName())
                        .number(h.getNumber())
                        .countryCode(country)
                        .source("OFFICIAL_CONFIG")
                        .build())
                .toList();
    }

    private static String resolveCountryCode(Trip trip) {
        String country = trip.getDestinationCountry();
        if (country == null || country.isBlank()) {
            return "IN";
        }
        String trimmed = country.trim();
        if (trimmed.length() == 2) {
            return trimmed.toUpperCase(Locale.ROOT);
        }
        if (trimmed.equalsIgnoreCase("India") || trimmed.equalsIgnoreCase("IN")) {
            return "IN";
        }
        return "IN";
    }

    private static String phoneNotice() {
        return "Facility phone numbers appear only when returned by the places provider. "
                + "Official emergency numbers are listed separately and are not invented.";
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
