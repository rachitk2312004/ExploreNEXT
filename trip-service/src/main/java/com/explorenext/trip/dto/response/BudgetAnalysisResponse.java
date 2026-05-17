package com.explorenext.trip.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BudgetAnalysisResponse {
    private BigDecimal budgetAmount;
    private BigDecimal totalCost;
    private BigDecimal budgetRemaining;
    private boolean withinBudget;
    private BigDecimal transportCost;
    private BigDecimal stayCost;
    private BigDecimal foodCost;
    private BigDecimal entryFees;
    private BigDecimal petrolCost;
    private BigDecimal rentalCost;
    private BigDecimal tollCost;
    private BigDecimal parkingCost;
    private BigDecimal emergencyBuffer;
    private List<OptimizationOptionResponse> optimizationOptions;

    /** Travelers used in the estimate. */
    private int travelerCount;
    private BigDecimal perPersonCost;
    private BigDecimal transportPerPerson;
    private BigDecimal stayPerPerson;
    private BigDecimal foodPerPerson;
    private int roomsRequired;
    private String stayPlanNote;
    private String transportPlanNote;
}
