package com.explorenext.trip.dto.request;

import com.explorenext.trip.enums.BudgetType;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

@Data
public class CreateTripRequest {
    private String title;
    @NotBlank
    private String destinationCity;
    private String destinationDistrict;
    private String destinationState;
    private String destinationCountry = "India";
    private Double destinationLat;
    private Double destinationLng;
    @NotNull
    private LocalDate startDate;
    @NotNull
    private LocalDate endDate;
    private LocalTime startTime;
    @NotNull
    @DecimalMin("0.01")
    private BigDecimal budgetAmount;
    @NotNull
    private BudgetType budgetType;
    @Min(1)
    private int memberCount = 1;
    private Set<String> preferenceSlugs;
}
