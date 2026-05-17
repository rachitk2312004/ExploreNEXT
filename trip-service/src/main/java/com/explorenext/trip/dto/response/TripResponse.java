package com.explorenext.trip.dto.response;

import com.explorenext.trip.enums.BudgetType;
import com.explorenext.trip.enums.TripStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TripResponse {
    private UUID id;
    private String title;
    private TripStatus status;
    private String destinationCity;
    private String destinationState;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal budgetAmount;
    private BudgetType budgetType;
    private int memberCount;
    private BigDecimal totalEstimatedCost;
    private BigDecimal budgetRemaining;
    private Boolean withinBudget;
    private BigDecimal totalDistanceKm;
    private Set<String> preferenceSlugs;
    private Instant createdAt;
    private Instant updatedAt;
}
