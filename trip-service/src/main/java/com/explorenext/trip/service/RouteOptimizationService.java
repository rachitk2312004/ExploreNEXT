package com.explorenext.trip.service;

import com.explorenext.trip.integration.GoogleMapsClient;
import com.explorenext.trip.integration.PlaceCardDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RouteOptimizationService {
    private final GoogleMapsClient googleMapsClient;

    public List<List<PlaceCandidate>> clusterAndSplitByDays(
            List<PlaceCardDto> places,
            int dayCount,
            int placesPerDay,
            double startLat,
            double startLng,
            boolean respectOpeningHours) {
        if (places.isEmpty()) {
            return Collections.emptyList();
        }
        List<PlaceCandidate> candidates = new ArrayList<>();
        int i = 0;
        for (PlaceCardDto p : places) {
            double lat;
            double lng;
            if (p.getLatitude() != null && p.getLongitude() != null) {
                lat = p.getLatitude();
                lng = p.getLongitude();
            } else {
                double offset = (p.getDistanceKm() != null ? p.getDistanceKm() : (i + 1) * 2.0) / 111.0;
                double angle = (i * 137.5) % 360;
                double rad = Math.toRadians(angle);
                lat = startLat + offset * Math.cos(rad);
                lng = startLng + offset * Math.sin(rad);
            }
            candidates.add(new PlaceCandidate(
                    p.getId(),
                    p.getName(),
                    p.getSlug(),
                    lat,
                    lng,
                    p.getDistanceKm() != null ? p.getDistanceKm() : 0,
                    p.getOpenNow() == null || p.getOpenNow(),
                    p.isFreeEntry() ? 0 : 100,
                    p.getCategoryNames() != null && !p.getCategoryNames().isEmpty()
                            ? p.getCategoryNames().get(0) : null));
            i++;
        }

        List<PlaceCandidate> ordered = nearestNeighborOrder(candidates, startLat, startLng, respectOpeningHours);
        List<List<PlaceCandidate>> days = new ArrayList<>();
        for (int d = 0; d < dayCount; d++) {
            days.add(new ArrayList<>());
        }
        int idx = 0;
        for (PlaceCandidate c : ordered) {
            int day = Math.min(idx / placesPerDay, dayCount - 1);
            if (days.get(day).size() < placesPerDay) {
                days.get(day).add(c);
                idx++;
            }
        }
        return days.stream().filter(day -> !day.isEmpty()).toList();
    }

    private List<PlaceCandidate> nearestNeighborOrder(
            List<PlaceCandidate> places, double startLat, double startLng, boolean respectOpeningHours) {
        List<PlaceCandidate> remaining = new ArrayList<>(places);
        List<PlaceCandidate> ordered = new ArrayList<>();
        double curLat = startLat;
        double curLng = startLng;
        while (!remaining.isEmpty()) {
            PlaceCandidate next = null;
            double bestScore = Double.MAX_VALUE;
            for (PlaceCandidate p : remaining) {
                if (respectOpeningHours && Boolean.FALSE.equals(p.openNow())) {
                    continue;
                }
                var leg = googleMapsClient.distanceAndDuration(curLat, curLng, p.lat(), p.lng());
                double score = leg.distanceKm();
                if (score < bestScore) {
                    bestScore = score;
                    next = p;
                }
            }
            if (next == null) {
                next = remaining.get(0);
            }
            ordered.add(next);
            remaining.remove(next);
            curLat = next.lat();
            curLng = next.lng();
        }
        return ordered;
    }

    public LocalTime[] scheduleVisitTimes(LocalTime start, int durationMinutes, int travelMinutes) {
        LocalTime arrival = start.plusMinutes(travelMinutes);
        LocalTime departure = arrival.plusMinutes(durationMinutes);
        return new LocalTime[]{arrival, departure};
    }

    public record PlaceCandidate(
            UUID externalPlaceId,
            String name,
            String slug,
            double lat,
            double lng,
            double seedDistanceKm,
            Boolean openNow,
            int defaultEntryFee,
            String categorySlug) {}
}
