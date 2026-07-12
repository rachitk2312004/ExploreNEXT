package com.explorenext.trip.integration;

import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.enums.EmergencyLocationType;
import com.explorenext.trip.exception.TripException;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeoutException;

/**
 * Google Places Nearby Search + Details for emergency facilities.
 * Never invents POIs or phone numbers.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GooglePlacesClient {
    private final AppProperties props;
    private final WebClient.Builder webClientBuilder;

    public boolean isConfigured() {
        String key = props.getGoogleMapsApiKey();
        return key != null && !key.isBlank();
    }

    public List<PlaceResult> nearbySearch(double lat, double lng, EmergencyLocationType type) {
        if (!isConfigured()) {
            throw new TripException(
                    "Emergency places provider is not configured",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "EMERGENCY_PROVIDER_UNAVAILABLE");
        }
        String placeType = toGoogleType(type);
        int radius = Math.max(500, props.getEmergency().getSearchRadiusMeters());
        Duration timeout = Duration.ofMillis(Math.max(2000, props.getEmergency().getTimeoutMs()));
        String apiKey = props.getGoogleMapsApiKey();

        try {
            URI uri = UriComponentsBuilder
                    .fromHttpUrl(apiBase() + "/maps/api/place/nearbysearch/json")
                    .queryParam("location", lat + "," + lng)
                    .queryParam("radius", radius)
                    .queryParam("type", placeType)
                    .queryParam("key", apiKey)
                    .build(true)
                    .toUri();

            JsonNode root = webClientBuilder.build()
                    .get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .timeout(timeout)
                    .block();

            if (root == null) {
                throw new TripException(
                        "Emergency places provider returned an empty response",
                        HttpStatus.BAD_GATEWAY,
                        "EMERGENCY_PROVIDER_UNAVAILABLE");
            }

            String status = root.path("status").asText("");
            if ("OVER_QUERY_LIMIT".equals(status) || "RESOURCE_EXHAUSTED".equals(status)) {
                throw new TripException(
                        "Emergency places provider rate limit exceeded",
                        HttpStatus.TOO_MANY_REQUESTS,
                        "EMERGENCY_RATE_LIMITED");
            }
            if ("REQUEST_DENIED".equals(status) || "INVALID_REQUEST".equals(status)) {
                log.warn("Google Places nearby search denied: {} — {}", status, root.path("error_message").asText());
                throw new TripException(
                        "Emergency places provider rejected the request",
                        HttpStatus.BAD_GATEWAY,
                        "EMERGENCY_PROVIDER_UNAVAILABLE");
            }
            if ("ZERO_RESULTS".equals(status)) {
                return List.of();
            }
            if (!"OK".equals(status)) {
                throw new TripException(
                        "Emergency places provider returned status " + status,
                        HttpStatus.BAD_GATEWAY,
                        "EMERGENCY_PROVIDER_UNAVAILABLE");
            }

            int max = Math.max(1, props.getEmergency().getMaxResults());
            List<PlaceResult> results = new ArrayList<>();
            for (JsonNode result : root.path("results")) {
                if (results.size() >= max) {
                    break;
                }
                String placeId = result.path("place_id").asText(null);
                String name = result.path("name").asText(null);
                JsonNode loc = result.path("geometry").path("location");
                if (name == null || name.isBlank() || !loc.has("lat") || !loc.has("lng")) {
                    continue;
                }
                double pLat = loc.path("lat").asDouble();
                double pLng = loc.path("lng").asDouble();
                String vicinity = result.path("vicinity").asText(null);
                if (vicinity == null || vicinity.isBlank()) {
                    vicinity = result.path("formatted_address").asText(null);
                }
                PlaceDetails details = placeId != null ? placeDetails(placeId, timeout) : PlaceDetails.empty();
                results.add(new PlaceResult(
                        placeId,
                        name,
                        pLat,
                        pLng,
                        details.phone(),
                        details.address() != null ? details.address() : vicinity,
                        "GOOGLE_PLACES"));
            }
            return results;
        } catch (TripException ex) {
            throw ex;
        } catch (WebClientResponseException.TooManyRequests ex) {
            throw new TripException(
                    "Emergency places provider rate limit exceeded",
                    HttpStatus.TOO_MANY_REQUESTS,
                    "EMERGENCY_RATE_LIMITED");
        } catch (Exception ex) {
            if (isTimeout(ex)) {
                throw new TripException(
                        "Emergency places provider timed out",
                        HttpStatus.GATEWAY_TIMEOUT,
                        "EMERGENCY_TIMEOUT");
            }
            log.warn("Google Places nearby search failed: {}", ex.toString());
            throw new TripException(
                    "Emergency places provider is temporarily unavailable",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "EMERGENCY_PROVIDER_UNAVAILABLE");
        }
    }

    private PlaceDetails placeDetails(String placeId, Duration timeout) {
        try {
            URI uri = UriComponentsBuilder
                    .fromHttpUrl(apiBase() + "/maps/api/place/details/json")
                    .queryParam("place_id", placeId)
                    .queryParam("fields", "formatted_phone_number,international_phone_number,formatted_address")
                    .queryParam("key", props.getGoogleMapsApiKey())
                    .build(true)
                    .toUri();
            JsonNode root = webClientBuilder.build()
                    .get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .timeout(timeout)
                    .block();
            if (root == null || !"OK".equals(root.path("status").asText())) {
                return PlaceDetails.empty();
            }
            JsonNode result = root.path("result");
            String phone = textOrNull(result, "international_phone_number");
            if (phone == null) {
                phone = textOrNull(result, "formatted_phone_number");
            }
            String address = textOrNull(result, "formatted_address");
            return new PlaceDetails(phone, address);
        } catch (Exception ex) {
            log.debug("Place details unavailable for {}: {}", placeId, ex.getMessage());
            return PlaceDetails.empty();
        }
    }

    private String apiBase() {
        String override = props.getEmergency().getPlacesApiBaseUrl();
        if (override != null && !override.isBlank()) {
            return override.endsWith("/") ? override.substring(0, override.length() - 1) : override;
        }
        return "https://maps.googleapis.com";
    }

    private static String toGoogleType(EmergencyLocationType type) {
        return switch (type) {
            case HOSPITAL -> "hospital";
            case POLICE -> "police";
            case PHARMACY -> "pharmacy";
            case GARAGE -> "car_repair";
        };
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode v = node.path(field);
        if (v.isMissingNode() || v.isNull()) {
            return null;
        }
        String s = v.asText();
        return s == null || s.isBlank() ? null : s;
    }

    private static boolean isTimeout(Throwable t) {
        Throwable cur = t;
        while (cur != null) {
            if (cur instanceof TimeoutException) {
                return true;
            }
            if (cur.getClass().getName().contains("Timeout")) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }

    public record PlaceResult(
            String providerPlaceId,
            String name,
            double latitude,
            double longitude,
            String phone,
            String address,
            String source) {}

    private record PlaceDetails(String phone, String address) {
        static PlaceDetails empty() {
            return new PlaceDetails(null, null);
        }
    }
}
