package com.explorenext.trip.service;

import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.entity.Trip;
import com.explorenext.trip.enums.EmergencyLocationType;
import com.explorenext.trip.exception.TripException;
import com.explorenext.trip.integration.GooglePlacesClient;
import com.explorenext.trip.repository.EmergencyLocationRepository;
import com.explorenext.trip.repository.TripRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmergencyServiceTest {

    @Mock TripRepository tripRepository;
    @Mock EmergencyLocationRepository emergencyRepository;
    @Mock GooglePlacesClient googlePlacesClient;

    private AppProperties appProperties;
    private EmergencyService emergencyService;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getEmergency().setProvider("GOOGLE_PLACES");
        appProperties.getEmergency().setCacheTtlHours(24);
        TripMapper tripMapper = new TripMapper(null, null, null, new ObjectMapper());
        emergencyService = new EmergencyService(
                tripRepository, emergencyRepository, tripMapper, googlePlacesClient, appProperties);
    }

    @Test
    void requiresDestinationCoordinates() {
        UUID tripId = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        Trip trip = new Trip();
        trip.setDestinationCity("Manali");
        trip.setDestinationCountry("India");
        when(tripRepository.findByIdAndOwnerUserIdAndDeletedFalse(tripId, owner)).thenReturn(Optional.of(trip));

        TripException ex = assertThrows(TripException.class,
                () -> emergencyService.findNearby(tripId, owner, EmergencyLocationType.HOSPITAL));
        assertEquals("EMERGENCY_LOCATION_REQUIRED", ex.getErrorCode());
        verifyNoInteractions(googlePlacesClient);
    }

    @Test
    void disabledProviderFailsClosed() {
        appProperties.getEmergency().setProvider("DISABLED");
        UUID tripId = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        Trip trip = tripWithCoords();
        when(tripRepository.findByIdAndOwnerUserIdAndDeletedFalse(tripId, owner)).thenReturn(Optional.of(trip));

        TripException ex = assertThrows(TripException.class,
                () -> emergencyService.findNearby(tripId, owner, EmergencyLocationType.POLICE));
        assertEquals("EMERGENCY_PROVIDER_UNAVAILABLE", ex.getErrorCode());
    }

    @Test
    void returnsProviderResultsWithoutInventingPhones() {
        UUID tripId = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        Trip trip = tripWithCoords();
        trip.setId(tripId);
        when(tripRepository.findByIdAndOwnerUserIdAndDeletedFalse(tripId, owner)).thenReturn(Optional.of(trip));
        when(emergencyRepository.findByTripIdAndLocationTypeAndDeletedFalse(tripId, EmergencyLocationType.HOSPITAL))
                .thenReturn(List.of());
        when(googlePlacesClient.nearbySearch(anyDouble(), anyDouble(), eq(EmergencyLocationType.HOSPITAL)))
                .thenReturn(List.of(new GooglePlacesClient.PlaceResult(
                        "pid-1", "Civil Hospital", 32.24, 77.19, null, "Mall Road", "GOOGLE_PLACES")));
        when(emergencyRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        var result = emergencyService.findNearby(tripId, owner, EmergencyLocationType.HOSPITAL);
        assertEquals(1, result.getLocations().size());
        assertNull(result.getLocations().get(0).getPhone());
        assertEquals("GOOGLE_PLACES", result.getSource());
        assertFalse(result.getHelplines().isEmpty());
        assertEquals("112", result.getHelplines().get(0).getNumber());
    }

    @Test
    void emptyProviderResultsReturnSafeEmptyWithHelplines() {
        UUID tripId = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        Trip trip = tripWithCoords();
        when(tripRepository.findByIdAndOwnerUserIdAndDeletedFalse(tripId, owner)).thenReturn(Optional.of(trip));
        when(emergencyRepository.findByTripIdAndLocationTypeAndDeletedFalse(any(), any())).thenReturn(List.of());
        when(googlePlacesClient.nearbySearch(anyDouble(), anyDouble(), any())).thenReturn(List.of());

        var result = emergencyService.findNearby(tripId, owner, EmergencyLocationType.GARAGE);
        assertTrue(result.getLocations().isEmpty());
        assertFalse(result.getHelplines().isEmpty());
        verify(emergencyRepository, never()).saveAll(anyList());
    }

    @Test
    void prodValidatorRequiresMapsKey() {
        AppProperties props = new AppProperties();
        props.getEmergency().setProvider("GOOGLE_PLACES");
        props.setGoogleMapsApiKey("");
        org.springframework.mock.env.MockEnvironment env = new org.springframework.mock.env.MockEnvironment();
        env.setActiveProfiles("prod");
        EmergencyPlacesSecretsValidator validator = new EmergencyPlacesSecretsValidator(props, env);
        assertThrows(IllegalStateException.class, validator::validate);
    }

    @Test
    void prodValidatorAllowsDisabledWithoutKey() {
        AppProperties props = new AppProperties();
        props.getEmergency().setProvider("DISABLED");
        props.setGoogleMapsApiKey("");
        org.springframework.mock.env.MockEnvironment env = new org.springframework.mock.env.MockEnvironment();
        env.setActiveProfiles("prod");
        EmergencyPlacesSecretsValidator validator = new EmergencyPlacesSecretsValidator(props, env);
        assertDoesNotThrow(validator::validate);
    }

    private static Trip tripWithCoords() {
        Trip trip = new Trip();
        trip.setDestinationCity("Manali");
        trip.setDestinationCountry("India");
        trip.setDestinationLat(32.2396);
        trip.setDestinationLng(77.1887);
        return trip;
    }
}
