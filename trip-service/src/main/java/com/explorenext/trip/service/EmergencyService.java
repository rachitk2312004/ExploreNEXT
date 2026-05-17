package com.explorenext.trip.service;

import com.explorenext.trip.dto.response.EmergencyLocationResponse;
import com.explorenext.trip.entity.EmergencyLocation;
import com.explorenext.trip.entity.Trip;
import com.explorenext.trip.enums.EmergencyLocationType;
import com.explorenext.trip.exception.TripException;
import com.explorenext.trip.integration.GoogleMapsClient;
import com.explorenext.trip.repository.EmergencyLocationRepository;
import com.explorenext.trip.repository.TripRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmergencyService {
    private final TripRepository tripRepository;
    private final EmergencyLocationRepository emergencyRepository;
    private final TripMapper tripMapper;

    @Transactional
    public List<EmergencyLocationResponse> findNearby(UUID tripId, UUID ownerId, EmergencyLocationType type) {
        Trip trip = tripRepository.findByIdAndOwnerUserIdAndDeletedFalse(tripId, ownerId)
                .orElseThrow(() -> new TripException("Trip not found", HttpStatus.NOT_FOUND));

        double lat = trip.getDestinationLat() != null ? trip.getDestinationLat() : 28.6139;
        double lng = trip.getDestinationLng() != null ? trip.getDestinationLng() : 77.2090;

        var existing = emergencyRepository.findByTripIdAndLocationTypeAndDeletedFalse(tripId, type);
        if (!existing.isEmpty()) {
            return existing.stream().map(tripMapper::toEmergency).toList();
        }

        var mock = mockLocations(trip, lat, lng, type);
        emergencyRepository.saveAll(mock);
        return mock.stream().map(tripMapper::toEmergency).toList();
    }

    private List<EmergencyLocation> mockLocations(Trip trip, double lat, double lng, EmergencyLocationType type) {
        var list = new ArrayList<EmergencyLocation>();
        String prefix = switch (type) {
            case HOSPITAL -> "City Hospital";
            case POLICE -> "Police Station";
            case GARAGE -> "Auto Care Garage";
            case PHARMACY -> "24x7 Pharmacy";
        };
        for (int i = 1; i <= 3; i++) {
            double offset = i * 0.01;
            double pLat = lat + offset;
            double pLng = lng + offset;
            double km = GoogleMapsClient.haversineKm(lat, lng, pLat, pLng);
            list.add(EmergencyLocation.builder()
                    .trip(trip)
                    .cacheKey(trip.getId() + ":" + type.name())
                    .name(prefix + " #" + i)
                    .locationType(type)
                    .latitude(pLat)
                    .longitude(pLng)
                    .distanceKm(BigDecimal.valueOf(km).setScale(2, RoundingMode.HALF_UP))
                    .phone("+91-11-2345-67" + i)
                    .address("Near " + trip.getDestinationCity() + ", " + trip.getDestinationState())
                    .build());
        }
        return list;
    }
}
