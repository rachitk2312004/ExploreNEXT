package com.explorenext.trip.ai.integration;

import com.explorenext.trip.ai.planner.TravelIntent;
import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.integration.PlaceApiWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingIntegrationClient {
    private final AppProperties props;
    private final WebClient.Builder webClientBuilder;

    public PlannerSearchResult search(TravelIntent intent) {
        try {
            var response = webClientBuilder.baseUrl(props.getBookingServiceBaseUrl()).build()
                    .get()
                    .uri(uriBuilder -> {
                        var b = uriBuilder.path("/api/v1/planner/search")
                                .queryParam("destination", intent.destination())
                                .queryParam("budget", intent.budget())
                                .queryParam("startDate", intent.startDate())
                                .queryParam("endDate", intent.endDate())
                                .queryParam("groupSize", intent.groupSize())
                                .queryParam("durationDays", intent.durationDays())
                                .queryParam("accommodation", intent.accommodationPreference().name());
                        intent.transportPreferences().forEach(t -> b.queryParam("transport", t));
                        intent.activities().forEach(a -> b.queryParam("activities", a));
                        intent.landmarks().forEach(l -> b.queryParam("landmarks", l));
                        return b.build();
                    })
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<PlaceApiWrapper<PlannerSearchResult>>() {})
                    .block();
            if (response != null && response.getData() != null) {
                return response.getData();
            }
        } catch (Exception e) {
            log.warn("Booking planner search failed for {}: {}", intent.destination(), e.getMessage());
        }
        return emptyResult();
    }

    private static PlannerSearchResult emptyResult() {
        PlannerSearchResult result = new PlannerSearchResult();
        result.setAccommodations(Collections.emptyList());
        result.setTransport(Collections.emptyList());
        result.setActivities(Collections.emptyList());
        return result;
    }
}
