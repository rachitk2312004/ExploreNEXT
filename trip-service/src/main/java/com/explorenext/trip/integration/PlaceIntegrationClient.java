package com.explorenext.trip.integration;

import com.explorenext.trip.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class PlaceIntegrationClient {
    private final AppProperties props;
    private final WebClient.Builder webClientBuilder;

    public List<PlaceCardDto> searchPlaces(String city, Set<String> categorySlugs, Double lat, Double lng, Double radiusKm, int size) {
        try {
            var uri = webClientBuilder.baseUrl(props.getPlaceServiceBaseUrl()).build()
                    .get()
                    .uri(uriBuilder -> {
                        var b = uriBuilder.path("/api/v1/places/search")
                                .queryParam("city", city)
                                .queryParam("size", size)
                                .queryParam("page", 0);
                        if (lat != null) {
                            b.queryParam("lat", lat);
                        }
                        if (lng != null) {
                            b.queryParam("lng", lng);
                        }
                        if (radiusKm != null) {
                            b.queryParam("radiusKm", radiusKm);
                        }
                        if (categorySlugs != null) {
                            categorySlugs.forEach(slug -> b.queryParam("categories", slug));
                        }
                        return b.build();
                    });
            var response = uri.retrieve()
                    .bodyToMono(new ParameterizedTypeReference<PlaceApiWrapper<PlaceSearchPageDto>>() {})
                    .block();
            if (response != null && response.getData() != null && response.getData().getContent() != null) {
                return response.getData().getContent();
            }
        } catch (Exception e) {
            log.warn("Place service search failed for city {}: {}", city, e.getMessage());
        }
        return Collections.emptyList();
    }

    public List<PlaceCardDto> fetchPlacesByIds(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            var response = webClientBuilder.baseUrl(props.getPlaceServiceBaseUrl()).build()
                    .get()
                    .uri(uriBuilder -> {
                        var b = uriBuilder.path("/api/v1/places/search")
                                .queryParam("size", ids.size())
                                .queryParam("page", 0);
                        ids.forEach(id -> b.queryParam("ids", id));
                        return b.build();
                    })
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<PlaceApiWrapper<PlaceSearchPageDto>>() {})
                    .block();
            if (response != null && response.getData() != null && response.getData().getContent() != null) {
                return response.getData().getContent();
            }
        } catch (Exception e) {
            log.warn("Place service fetch by ids failed: {}", e.getMessage());
        }
        return Collections.emptyList();
    }

    public PlaceCardDto fetchPlaceById(UUID id) {
        var list = fetchPlacesByIds(List.of(id));
        return list.isEmpty() ? null : list.get(0);
    }
}
