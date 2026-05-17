package com.explorenext.trip.integration;

import com.explorenext.trip.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OpenWeatherClient {
    private final AppProperties props;
    private final WebClient.Builder webClientBuilder;

    public List<ForecastDay> fetchForecast(double lat, double lng, LocalDate start, LocalDate end) {
        String apiKey = props.getOpenWeatherApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            return mockForecast(start, end);
        }
        try {
            JsonNode root = webClientBuilder.build()
                    .get()
                    .uri("https://api.openweathermap.org/data/2.5/forecast?lat={lat}&lon={lon}&appid={key}&units=metric",
                            lat, lng, apiKey)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block();
            if (root == null || !root.has("list")) {
                return mockForecast(start, end);
            }
            return parseForecast(root, start, end);
        } catch (Exception e) {
            log.warn("OpenWeather API failed: {}", e.getMessage());
            return mockForecast(start, end);
        }
    }

    private List<ForecastDay> parseForecast(JsonNode root, LocalDate start, LocalDate end) {
        var days = new ArrayList<ForecastDay>();
        var seen = new java.util.HashSet<LocalDate>();
        for (JsonNode item : root.get("list")) {
            String dtTxt = item.get("dt_txt").asText();
            LocalDate date = LocalDate.parse(dtTxt.substring(0, 10));
            if (date.isBefore(start) || date.isAfter(end) || !seen.add(date)) {
                continue;
            }
            JsonNode main = item.get("main");
            JsonNode weather = item.get("weather").get(0);
            days.add(new ForecastDay(
                    date,
                    BigDecimal.valueOf(main.get("temp_min").asDouble()),
                    BigDecimal.valueOf(main.get("temp_max").asDouble()),
                    weather.get("main").asText(),
                    main.has("humidity") ? main.get("humidity").asInt() : null,
                    weather.get("main").asText().toLowerCase().contains("rain") ? "RAIN" : null,
                    weather.get("main").asText().toLowerCase().contains("rain")
                            ? "Rain expected — consider indoor alternatives" : null,
                    item.toString()));
        }
        if (days.isEmpty()) {
            return mockForecast(start, end);
        }
        return days;
    }

    public List<ForecastDay> mockForecast(LocalDate start, LocalDate end) {
        var list = new ArrayList<ForecastDay>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            boolean rain = d.getDayOfWeek().getValue() % 5 == 0;
            list.add(new ForecastDay(
                    d,
                    new BigDecimal("22"),
                    new BigDecimal("32"),
                    rain ? "Light rain" : "Clear sky",
                    65,
                    rain ? "RAIN" : null,
                    rain ? "Light rain expected — pack an umbrella" : null,
                    null));
        }
        return list;
    }

    public record ForecastDay(
            LocalDate date,
            BigDecimal tempMin,
            BigDecimal tempMax,
            String description,
            Integer humidity,
            String alertType,
            String alertMessage,
            String rawJson) {}
}
