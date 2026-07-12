package com.explorenext.trip.integration;

import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.enums.EmergencyLocationType;
import com.explorenext.trip.exception.TripException;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class GooglePlacesClientTest {

    private MockWebServer server;
    private GooglePlacesClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        AppProperties props = new AppProperties();
        props.setGoogleMapsApiKey("test-key");
        props.getEmergency().setTimeoutMs(3000);
        props.getEmergency().setMaxResults(5);
        props.getEmergency().setSearchRadiusMeters(5000);
        props.getEmergency().setPlacesApiBaseUrl(server.url("/").toString().replaceAll("/$", ""));
        client = new GooglePlacesClient(props, WebClient.builder());
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    void unconfiguredFailsClosed() {
        AppProperties props = new AppProperties();
        props.setGoogleMapsApiKey("");
        GooglePlacesClient bare = new GooglePlacesClient(props, WebClient.builder());
        TripException ex = assertThrows(TripException.class,
                () -> bare.nearbySearch(32.2, 77.1, EmergencyLocationType.HOSPITAL));
        assertEquals("EMERGENCY_PROVIDER_UNAVAILABLE", ex.getErrorCode());
    }

    @Test
    void zeroResultsReturnsEmpty() {
        server.enqueue(json("{\"status\":\"ZERO_RESULTS\",\"results\":[]}"));
        assertTrue(client.nearbySearch(32.2, 77.1, EmergencyLocationType.POLICE).isEmpty());
    }

    @Test
    void successMapsProviderFieldsWithoutInventingPhone() {
        server.enqueue(json("""
                {
                  "status":"OK",
                  "results":[{
                    "place_id":"abc",
                    "name":"District Hospital",
                    "vicinity":"Mall Road",
                    "geometry":{"location":{"lat":32.24,"lng":77.19}}
                  }]
                }
                """));
        server.enqueue(json("{\"status\":\"OK\",\"result\":{}}"));
        var results = client.nearbySearch(32.2, 77.1, EmergencyLocationType.HOSPITAL);
        assertEquals(1, results.size());
        assertEquals("District Hospital", results.get(0).name());
        assertNull(results.get(0).phone());
        assertEquals("GOOGLE_PLACES", results.get(0).source());
    }

    @Test
    void overQueryLimitMapped() {
        server.enqueue(json("{\"status\":\"OVER_QUERY_LIMIT\"}"));
        TripException ex = assertThrows(TripException.class,
                () -> client.nearbySearch(32.2, 77.1, EmergencyLocationType.GARAGE));
        assertEquals("EMERGENCY_RATE_LIMITED", ex.getErrorCode());
    }

    private static MockResponse json(String body) {
        return new MockResponse().setBody(body).addHeader("Content-Type", "application/json");
    }
}
