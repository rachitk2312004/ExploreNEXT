package com.explorenext.trip.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItineraryResponse {
    private UUID tripId;
    private BigDecimal totalDistanceKm;
    private List<DayPlan> days;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DayPlan {
        private int dayNumber;
        private LocalDate planDate;
        private String title;
        private BigDecimal totalDistanceKm;
        private List<PlaceStop> places;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlaceStop {
        private UUID id;
        private UUID externalPlaceId;
        private String placeName;
        private String placeSlug;
        private int sequenceOrder;
        private LocalTime arrivalTime;
        private LocalTime departureTime;
        private Integer visitDurationMinutes;
        private BigDecimal distanceFromPrevKm;
        private BigDecimal entryFee;
        private Boolean openAtVisit;
    }
}
