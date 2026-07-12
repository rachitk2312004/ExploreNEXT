package com.explorenext.trip.service;

import com.explorenext.trip.dto.response.*;
import com.explorenext.trip.entity.*;
import com.explorenext.trip.repository.ItineraryDayRepository;
import com.explorenext.trip.repository.TripMemberRepository;
import com.explorenext.trip.repository.TripWeatherRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class TripMapper {
    private final TripMemberRepository memberRepository;
    private final ItineraryDayRepository itineraryDayRepository;
    private final TripWeatherRepository weatherRepository;
    private final ObjectMapper objectMapper;

    public TripResponse toSummary(Trip trip) {
        return TripResponse.builder()
                .id(trip.getId())
                .title(trip.getTitle())
                .status(trip.getStatus())
                .destinationCity(trip.getDestinationCity())
                .destinationState(trip.getDestinationState())
                .startDate(trip.getStartDate())
                .endDate(trip.getEndDate())
                .budgetAmount(trip.getBudgetAmount())
                .budgetType(trip.getBudgetType())
                .memberCount(trip.getMemberCount())
                .totalEstimatedCost(trip.getTotalEstimatedCost())
                .budgetRemaining(trip.getBudgetRemaining())
                .withinBudget(trip.getWithinBudget())
                .totalDistanceKm(trip.getTotalDistanceKm())
                .preferenceSlugs(copyPreferences(trip))
                .createdAt(trip.getCreatedAt())
                .updatedAt(trip.getUpdatedAt())
                .build();
    }

    public TripDetailResponse toDetail(Trip trip, BudgetAnalysisResponse budget, ItineraryResponse itinerary) {
        var members = memberRepository.findByTripIdAndDeletedFalseOrderByCreatedAtAsc(trip.getId()).stream()
                .map(m -> TripDetailResponse.MemberSummary.builder()
                        .id(m.getId())
                        .fullName(m.getFullName())
                        .age(m.getAge())
                        .gender(m.getGender())
                        .idProofUploaded(m.getIdProofUrl() != null && !m.getIdProofUrl().isBlank())
                        .build())
                .toList();
        return TripDetailResponse.builder()
                .id(trip.getId())
                .title(trip.getTitle())
                .status(trip.getStatus())
                .destinationCity(trip.getDestinationCity())
                .destinationDistrict(trip.getDestinationDistrict())
                .destinationState(trip.getDestinationState())
                .destinationCountry(trip.getDestinationCountry())
                .destinationLat(trip.getDestinationLat())
                .destinationLng(trip.getDestinationLng())
                .startDate(trip.getStartDate())
                .endDate(trip.getEndDate())
                .startTime(trip.getStartTime())
                .budgetAmount(trip.getBudgetAmount())
                .budgetType(trip.getBudgetType())
                .memberCount(trip.getMemberCount())
                .totalEstimatedCost(trip.getTotalEstimatedCost())
                .budgetRemaining(trip.getBudgetRemaining())
                .withinBudget(trip.getWithinBudget())
                .totalDistanceKm(trip.getTotalDistanceKm())
                .preferenceSlugs(copyPreferences(trip))
                .transportType(trip.getTransport() != null ? trip.getTransport().getTransportType() : null)
                .members(members)
                .budget(budget)
                .itinerary(itinerary)
                .weather(toWeatherList(trip.getId()))
                .shareToken(trip.getShareToken())
                .build();
    }

    public ItineraryResponse toItinerary(Trip trip) {
        var days = itineraryDayRepository.findByTripIdAndDeletedFalseOrderByDayNumberAsc(trip.getId()).stream()
                .map(d -> ItineraryResponse.DayPlan.builder()
                        .dayNumber(d.getDayNumber())
                        .planDate(d.getPlanDate())
                        .title(d.getTitle())
                        .totalDistanceKm(d.getTotalDistanceKm())
                        .places(d.getPlaces().stream()
                                .sorted(Comparator.comparingInt(ItineraryPlace::getSequenceOrder))
                                .map(p -> ItineraryResponse.PlaceStop.builder()
                                        .id(p.getId())
                                        .externalPlaceId(p.getExternalPlaceId())
                                        .placeName(p.getPlaceName())
                                        .placeSlug(p.getPlaceSlug())
                                        .sequenceOrder(p.getSequenceOrder())
                                        .arrivalTime(p.getArrivalTime())
                                        .departureTime(p.getDepartureTime())
                                        .visitDurationMinutes(p.getVisitDurationMinutes())
                                        .distanceFromPrevKm(p.getDistanceFromPrevKm())
                                        .entryFee(p.getEntryFee())
                                        .openAtVisit(p.getOpenAtVisit())
                                        .build())
                                .collect(Collectors.toList()))
                        .build())
                .toList();
        return ItineraryResponse.builder()
                .tripId(trip.getId())
                .totalDistanceKm(trip.getTotalDistanceKm())
                .days(days)
                .build();
    }

    public BudgetAnalysisResponse toBudget(BudgetEstimation est, Trip trip) {
        List<OptimizationOptionResponse> options = List.of();
        if (est.getOptimizationOptionsJson() != null) {
            try {
                options = objectMapper.readValue(est.getOptimizationOptionsJson(), new TypeReference<>() {});
            } catch (Exception ignored) {
            }
        }
        var builder = BudgetAnalysisResponse.builder()
                .budgetAmount(trip.getBudgetAmount())
                .totalCost(est.getTotalCost())
                .budgetRemaining(trip.getBudgetRemaining())
                .withinBudget(Boolean.TRUE.equals(trip.getWithinBudget()))
                .transportCost(est.getTransportCost())
                .stayCost(est.getStayCost())
                .foodCost(est.getFoodCost())
                .entryFees(est.getEntryFees())
                .petrolCost(est.getPetrolCost())
                .rentalCost(est.getRentalCost())
                .tollCost(est.getTollCost())
                .parkingCost(est.getParkingCost())
                .emergencyBuffer(est.getEmergencyBuffer())
                .optimizationOptions(options)
                .travelerCount(Math.max(1, trip.getMemberCount()));
        applyBreakdownJson(builder, est.getBreakdownJson(), est.getTotalCost(), trip.getMemberCount());
        return builder.build();
    }

    public List<WeatherResponse> toWeatherList(java.util.UUID tripId) {
        return weatherRepository.findByTripIdAndDeletedFalseOrderByForecastDateAsc(tripId).stream()
                .map(w -> WeatherResponse.builder()
                        .forecastDate(w.getForecastDate())
                        .tempMin(w.getTempMin())
                        .tempMax(w.getTempMax())
                        .description(w.getDescription())
                        .humidity(w.getHumidity())
                        .alertType(w.getAlertType())
                        .alertMessage(w.getAlertMessage())
                        .build())
                .toList();
    }

    private void applyBreakdownJson(
            BudgetAnalysisResponse.BudgetAnalysisResponseBuilder builder,
            String breakdownJson,
            BigDecimal totalCost,
            int memberCount) {
        if (breakdownJson == null || breakdownJson.isBlank()) {
            int paying = Math.max(1, memberCount);
            if (totalCost != null && paying > 0) {
                builder.perPersonCost(totalCost.divide(BigDecimal.valueOf(paying), 2, RoundingMode.HALF_UP));
            }
            return;
        }
        try {
            Map<String, Object> map = objectMapper.readValue(breakdownJson, new TypeReference<>() {});
            if (map.get("roomsRequired") instanceof Number n) {
                builder.roomsRequired(n.intValue());
            }
            if (map.get("stayPlanNote") != null) {
                builder.stayPlanNote(String.valueOf(map.get("stayPlanNote")));
            }
            if (map.get("transportPlanNote") != null) {
                builder.transportPlanNote(String.valueOf(map.get("transportPlanNote")));
            }
            if (map.get("perPersonCost") instanceof Number p) {
                builder.perPersonCost(BigDecimal.valueOf(p.doubleValue()));
            }
            if (map.get("travelerCount") instanceof Number t) {
                builder.travelerCount(t.intValue());
            }
        } catch (Exception ignored) {
        }
    }

    public EmergencyLocationResponse toEmergency(EmergencyLocation e) {
        return EmergencyLocationResponse.builder()
                .id(e.getId())
                .name(e.getName())
                .locationType(e.getLocationType())
                .latitude(e.getLatitude())
                .longitude(e.getLongitude())
                .distanceKm(e.getDistanceKm())
                .phone(e.getPhone())
                .address(e.getAddress())
                .source(e.getSource())
                .providerPlaceId(e.getProviderPlaceId())
                .phoneVerified(e.getPhone() != null && !e.getPhone().isBlank())
                .build();
    }

    private static Set<String> copyPreferences(Trip trip) {
        var prefs = trip.getPreferenceSlugs();
        return prefs == null || prefs.isEmpty() ? Set.of() : new HashSet<>(prefs);
    }
}
