package com.explorenext.trip.service;

import com.explorenext.trip.dto.request.AddItineraryPlaceRequest;
import com.explorenext.trip.dto.request.GenerateItineraryRequest;
import com.explorenext.trip.dto.response.ItineraryResponse;
import com.explorenext.trip.entity.*;
import com.explorenext.trip.enums.TripStatus;
import com.explorenext.trip.exception.TripException;
import com.explorenext.trip.integration.GoogleMapsClient;
import com.explorenext.trip.integration.PlaceCardDto;
import com.explorenext.trip.integration.PlaceIntegrationClient;
import com.explorenext.trip.repository.ItineraryDayRepository;
import com.explorenext.trip.repository.ItineraryPlaceRepository;
import com.explorenext.trip.repository.TripRepository;
import com.explorenext.trip.repository.TripRouteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class ItineraryEngineService {
    private final TripRepository tripRepository;
    private final ItineraryDayRepository itineraryDayRepository;
    private final ItineraryPlaceRepository itineraryPlaceRepository;
    private final TripRouteRepository tripRouteRepository;
    private final PlaceIntegrationClient placeClient;
    private final RouteOptimizationService routeOptimizationService;
    private final GoogleMapsClient googleMapsClient;
    private final BudgetEngineService budgetEngineService;
    private final TripMapper tripMapper;

    @Transactional
    public ItineraryResponse generate(UUID tripId, UUID ownerId, GenerateItineraryRequest req) {
        Trip trip = loadTrip(tripId, ownerId);
        int dayCount = (int) ChronoUnitDays(trip.getStartDate(), trip.getEndDate()) + 1;
        double lat = trip.getDestinationLat() != null ? trip.getDestinationLat() : 0;
        double lng = trip.getDestinationLng() != null ? trip.getDestinationLng() : 0;

        List<PlaceCardDto> places;
        if (req.getSelectedPlaceIds() != null && !req.getSelectedPlaceIds().isEmpty()) {
            places = placeClient.fetchPlacesByIds(req.getSelectedPlaceIds());
            if (places.isEmpty()) {
                throw new TripException("Selected places could not be loaded", HttpStatus.BAD_REQUEST);
            }
        } else {
            places = placeClient.searchPlaces(
                    trip.getDestinationCity(),
                    trip.getPreferenceSlugs(),
                    lat != 0 ? lat : null,
                    lng != 0 ? lng : null,
                    req.getSearchRadiusKm(),
                    dayCount * req.getPlacesPerDay() + 4);
        }

        clearItinerary(trip);

        var dayClusters = routeOptimizationService.clusterAndSplitByDays(
                places, dayCount, req.getPlacesPerDay(), lat, lng, req.isRespectOpeningHours());

        LocalTime cursor = trip.getStartTime() != null ? trip.getStartTime() : LocalTime.of(9, 0);
        BigDecimal totalKm = BigDecimal.ZERO;
        int dayNum = 1;

        for (var cluster : dayClusters) {
            LocalDate planDate = trip.getStartDate().plusDays(dayNum - 1);
            ItineraryDay day = ItineraryDay.builder()
                    .trip(trip)
                    .dayNumber(dayNum)
                    .planDate(planDate)
                    .title("Day " + dayNum + " — " + trip.getDestinationCity())
                    .build();
            trip.getItineraryDays().add(day);

            double prevLat = lat;
            double prevLng = lng;
            int seq = 1;
            BigDecimal dayKm = BigDecimal.ZERO;

            for (var candidate : cluster) {
                double placeLat = candidate.lat();
                double placeLng = candidate.lng();
                var leg = googleMapsClient.distanceAndDuration(prevLat, prevLng, placeLat, placeLng);
                int visitMins = 90;
                var times = routeOptimizationService.scheduleVisitTimes(cursor, visitMins, leg.durationMinutes());

                ItineraryPlace ip = ItineraryPlace.builder()
                        .itineraryDay(day)
                        .externalPlaceId(candidate.externalPlaceId())
                        .placeName(candidate.name())
                        .placeSlug(candidate.slug())
                        .latitude(placeLat)
                        .longitude(placeLng)
                        .sequenceOrder(seq++)
                        .arrivalTime(times[0])
                        .departureTime(times[1])
                        .visitDurationMinutes(visitMins)
                        .distanceFromPrevKm(BigDecimal.valueOf(leg.distanceKm()).setScale(2, RoundingMode.HALF_UP))
                        .entryFee(BigDecimal.valueOf(candidate.defaultEntryFee()))
                        .categorySlug(candidate.categorySlug())
                        .openAtVisit(candidate.openNow())
                        .build();
                day.getPlaces().add(ip);
                dayKm = dayKm.add(BigDecimal.valueOf(leg.distanceKm()));

                TripRoute route = TripRoute.builder()
                        .trip(trip)
                        .dayNumber(dayNum)
                        .fromLat(prevLat)
                        .fromLng(prevLng)
                        .toLat(placeLat)
                        .toLng(placeLng)
                        .distanceKm(BigDecimal.valueOf(leg.distanceKm()).setScale(2, RoundingMode.HALF_UP))
                        .durationMinutes(leg.durationMinutes())
                        .transportType(trip.getTransport() != null ? trip.getTransport().getTransportType() : null)
                        .build();
                trip.getRoutes().add(route);

                prevLat = placeLat;
                prevLng = placeLng;
                cursor = times[1];
            }
            day.setTotalDistanceKm(dayKm.setScale(2, RoundingMode.HALF_UP));
            totalKm = totalKm.add(dayKm);
            dayNum++;
        }

        trip.setTotalDistanceKm(totalKm.setScale(2, RoundingMode.HALF_UP));
        trip.setStatus(TripStatus.PLANNED);
        itineraryDayRepository.saveAll(trip.getItineraryDays());
        tripRouteRepository.saveAll(trip.getRoutes());
        tripRepository.save(trip);
        budgetEngineService.calculateAndSave(trip);
        return tripMapper.toItinerary(trip);
    }

    @Transactional(readOnly = true)
    public ItineraryResponse getItinerary(UUID tripId, UUID ownerId) {
        Trip trip = loadTrip(tripId, ownerId);
        if (trip.getItineraryDays().isEmpty()) {
            throw new TripException("Itinerary not generated yet", HttpStatus.NOT_FOUND);
        }
        return tripMapper.toItinerary(trip);
    }

    @Transactional
    public ItineraryResponse addPlace(UUID tripId, UUID ownerId, AddItineraryPlaceRequest req) {
        Trip trip = loadTrip(tripId, ownerId);
        PlaceCardDto card = placeClient.fetchPlaceById(req.getExternalPlaceId());
        if (card == null) {
            throw new TripException("Place not found", HttpStatus.NOT_FOUND);
        }

        ItineraryDay day = trip.getItineraryDays().stream()
                .filter(d -> d.getDayNumber() == req.getDayNumber())
                .findFirst()
                .orElseGet(() -> {
                    ItineraryDay created = ItineraryDay.builder()
                            .trip(trip)
                            .dayNumber(req.getDayNumber())
                            .planDate(trip.getStartDate().plusDays(req.getDayNumber() - 1))
                            .title("Day " + req.getDayNumber() + " — " + trip.getDestinationCity())
                            .build();
                    trip.getItineraryDays().add(created);
                    return created;
                });

        double destLat = trip.getDestinationLat() != null ? trip.getDestinationLat() : 0;
        double destLng = trip.getDestinationLng() != null ? trip.getDestinationLng() : 0;
        double placeLat = card.getLatitude() != null ? card.getLatitude() : destLat;
        double placeLng = card.getLongitude() != null ? card.getLongitude() : destLng;

        double prevLat = destLat;
        double prevLng = destLng;
        LocalTime cursor = trip.getStartTime() != null ? trip.getStartTime() : LocalTime.of(9, 0);
        if (!day.getPlaces().isEmpty()) {
            ItineraryPlace last = day.getPlaces().stream()
                    .max(Comparator.comparingInt(ItineraryPlace::getSequenceOrder))
                    .orElseThrow();
            prevLat = last.getLatitude();
            prevLng = last.getLongitude();
            cursor = last.getDepartureTime() != null ? last.getDepartureTime() : cursor;
        }

        var leg = googleMapsClient.distanceAndDuration(prevLat, prevLng, placeLat, placeLng);
        int visitMins = 90;
        var times = routeOptimizationService.scheduleVisitTimes(cursor, visitMins, leg.durationMinutes());
        int seq = day.getPlaces().stream().mapToInt(ItineraryPlace::getSequenceOrder).max().orElse(0) + 1;

        ItineraryPlace ip = ItineraryPlace.builder()
                .itineraryDay(day)
                .externalPlaceId(card.getId())
                .placeName(card.getName())
                .placeSlug(card.getSlug())
                .latitude(placeLat)
                .longitude(placeLng)
                .sequenceOrder(seq)
                .arrivalTime(times[0])
                .departureTime(times[1])
                .visitDurationMinutes(visitMins)
                .distanceFromPrevKm(BigDecimal.valueOf(leg.distanceKm()).setScale(2, RoundingMode.HALF_UP))
                .entryFee(BigDecimal.valueOf(card.isFreeEntry() ? 0 : 100))
                .categorySlug(card.getCategoryNames() != null && !card.getCategoryNames().isEmpty()
                        ? card.getCategoryNames().get(0) : null)
                .openAtVisit(card.getOpenNow())
                .build();
        day.getPlaces().add(ip);

        BigDecimal legKm = BigDecimal.valueOf(leg.distanceKm()).setScale(2, RoundingMode.HALF_UP);
        day.setTotalDistanceKm((day.getTotalDistanceKm() != null ? day.getTotalDistanceKm() : BigDecimal.ZERO).add(legKm));
        trip.setTotalDistanceKm((trip.getTotalDistanceKm() != null ? trip.getTotalDistanceKm() : BigDecimal.ZERO).add(legKm));

        TripRoute route = TripRoute.builder()
                .trip(trip)
                .dayNumber(day.getDayNumber())
                .fromLat(prevLat)
                .fromLng(prevLng)
                .toLat(placeLat)
                .toLng(placeLng)
                .distanceKm(legKm)
                .durationMinutes(leg.durationMinutes())
                .transportType(trip.getTransport() != null ? trip.getTransport().getTransportType() : null)
                .build();
        trip.getRoutes().add(route);

        tripRepository.save(trip);
        budgetEngineService.calculateAndSave(trip);
        return tripMapper.toItinerary(trip);
    }

    @Transactional
    public ItineraryResponse removePlace(UUID tripId, UUID placeId, UUID ownerId) {
        Trip trip = loadTrip(tripId, ownerId);
        ItineraryPlace place = itineraryPlaceRepository.findByIdAndTripId(placeId, tripId)
                .orElseThrow(() -> new TripException("Itinerary stop not found", HttpStatus.NOT_FOUND));

        ItineraryDay day = place.getItineraryDay();
        int removedSeq = place.getSequenceOrder();
        BigDecimal legKm = place.getDistanceFromPrevKm() != null ? place.getDistanceFromPrevKm() : BigDecimal.ZERO;

        day.getPlaces().remove(place);
        itineraryPlaceRepository.delete(place);

        AtomicInteger seq = new AtomicInteger(1);
        day.getPlaces().stream()
                .sorted(Comparator.comparingInt(ItineraryPlace::getSequenceOrder))
                .forEach(p -> p.setSequenceOrder(seq.getAndIncrement()));

        if (day.getTotalDistanceKm() != null) {
            BigDecimal dayKm = day.getTotalDistanceKm().subtract(legKm);
            day.setTotalDistanceKm(dayKm.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : dayKm);
        }
        if (trip.getTotalDistanceKm() != null) {
            BigDecimal tripKm = trip.getTotalDistanceKm().subtract(legKm);
            trip.setTotalDistanceKm(tripKm.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : tripKm);
        }

        removeRouteLeg(trip, day.getDayNumber(), removedSeq);

        tripRepository.save(trip);
        budgetEngineService.calculateAndSave(trip);
        return tripMapper.toItinerary(trip);
    }

    private void removeRouteLeg(Trip trip, int dayNumber, int sequenceOrder) {
        List<TripRoute> dayRoutes = trip.getRoutes().stream()
                .filter(r -> !r.isDeleted() && r.getDayNumber() != null && r.getDayNumber() == dayNumber)
                .sorted(Comparator.comparing(TripRoute::getCreatedAt))
                .toList();
        int index = Math.max(0, sequenceOrder - 1);
        if (index < dayRoutes.size()) {
            trip.getRoutes().remove(dayRoutes.get(index));
            tripRouteRepository.delete(dayRoutes.get(index));
        }
    }

    private void clearItinerary(Trip trip) {
        trip.getItineraryDays().clear();
        trip.getRoutes().clear();
        itineraryDayRepository.deleteByTripId(trip.getId());
        tripRouteRepository.deleteByTripId(trip.getId());
    }

    private Trip loadTrip(UUID tripId, UUID ownerId) {
        return tripRepository.findByIdAndOwnerUserIdAndDeletedFalse(tripId, ownerId)
                .orElseThrow(() -> new TripException("Trip not found", HttpStatus.NOT_FOUND));
    }

    private static long ChronoUnitDays(LocalDate start, LocalDate end) {
        return java.time.temporal.ChronoUnit.DAYS.between(start, end);
    }
}
