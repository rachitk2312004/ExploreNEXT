package com.explorenext.trip.integration;

import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.exception.TripException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class OpenWeatherClientSafetyTest {

    @Test
    void prodWithoutKeyFailsClosed() {
        AppProperties props = new AppProperties();
        props.setOpenWeatherApiKey("");
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        OpenWeatherClient client = new OpenWeatherClient(props, WebClient.builder(), env);
        TripException ex = assertThrows(TripException.class,
                () -> client.fetchForecast(32.2, 77.1, LocalDate.now(), LocalDate.now().plusDays(2)));
        assertEquals("WEATHER_UNAVAILABLE", ex.getErrorCode());
    }

    @Test
    void nonProdWithoutKeyUsesMock() {
        AppProperties props = new AppProperties();
        props.setOpenWeatherApiKey("");
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("dev");
        OpenWeatherClient client = new OpenWeatherClient(props, WebClient.builder(), env);
        var days = client.fetchForecast(32.2, 77.1, LocalDate.now(), LocalDate.now().plusDays(1));
        assertFalse(days.isEmpty());
    }
}
