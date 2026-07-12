package com.explorenext.trip.dto.response;

import com.explorenext.trip.enums.BudgetType;
import com.explorenext.trip.enums.TripStatus;
import com.explorenext.trip.enums.TransportType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TripDetailResponse {
    private UUID id;
    private String title;
    private TripStatus status;
    private String destinationCity;
    private String destinationDistrict;
    private String destinationState;
    private String destinationCountry;
    private Double destinationLat;
    private Double destinationLng;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalTime startTime;
    private BigDecimal budgetAmount;
    private BudgetType budgetType;
    private int memberCount;
    private BigDecimal totalEstimatedCost;
    private BigDecimal budgetRemaining;
    private Boolean withinBudget;
    private BigDecimal totalDistanceKm;
    private Set<String> preferenceSlugs;
    private TransportType transportType;
    private List<MemberSummary> members;
    private BudgetAnalysisResponse budget;
    private ItineraryResponse itinerary;
    private List<WeatherResponse> weather;

    /** Opaque token for {@code GET /api/v1/trips/shared/{token}} (owner-facing only). */
    private String shareToken;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemberSummary {
        private UUID id;
        private String fullName;
        private Integer age;
        private String gender;
        private boolean idProofUploaded;
    }
}
