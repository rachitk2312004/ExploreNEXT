package com.explorenext.trip.dto.request;

import com.explorenext.trip.enums.TransportType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class TripTransportRequest {
    @NotNull
    private TransportType transportType;
    private boolean preferred = true;
    private BigDecimal estimatedCost;
    private Integer estimatedDurationMinutes;
    private String comfortLevel;
    private BigDecimal fuelCostPerKm;
    private BigDecimal tollEstimate;
    private BigDecimal parkingEstimate;
    private String personalVehiclePlate;
}
