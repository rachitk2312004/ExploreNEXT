package com.explorenext.trip.integration;

import com.explorenext.trip.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Slf4j
@Component
@RequiredArgsConstructor
public class GoogleMapsClient {
    private final AppProperties props;
    private final WebClient.Builder webClientBuilder;

    public RouteLeg distanceAndDuration(double fromLat, double fromLng, double toLat, double toLng) {
        String apiKey = props.getGoogleMapsApiKey();
        if (apiKey != null && !apiKey.isBlank()) {
            try {
                JsonNode root = webClientBuilder.build()
                        .get()
                        .uri("https://maps.googleapis.com/maps/api/distancematrix/json?origins={o}&destinations={d}&key={k}",
                                fromLat + "," + fromLng, toLat + "," + toLng, apiKey)
                        .retrieve()
                        .bodyToMono(JsonNode.class)
                        .block();
                if (root != null && "OK".equals(root.path("rows").get(0).path("elements").get(0).path("status").asText())) {
                    JsonNode el = root.path("rows").get(0).path("elements").get(0);
                    double km = el.path("distance").path("value").asDouble() / 1000.0;
                    int minutes = (int) Math.ceil(el.path("duration").path("value").asDouble() / 60.0);
                    return new RouteLeg(km, minutes);
                }
            } catch (Exception e) {
                log.warn("Google Maps API failed, using haversine: {}", e.getMessage());
            }
        }
        return haversineFallback(fromLat, fromLng, toLat, toLng);
    }

    public RouteLeg haversineFallback(double fromLat, double fromLng, double toLat, double toLng) {
        double km = haversineKm(fromLat, fromLng, toLat, toLng);
        int minutes = (int) Math.max(5, Math.ceil(km / 40.0 * 60));
        return new RouteLeg(km, minutes);
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public record RouteLeg(double distanceKm, int durationMinutes) {}
}
