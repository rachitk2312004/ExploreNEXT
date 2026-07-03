package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.RideServiceType;
import com.explorenext.booking.enums.VehicleCategory;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Request a fare estimate for a trip. Provide either a specific {@code vehicleId} or a
 * {@code requestedCategory}; coordinates drive route distance/time, or pass an explicit
 * {@code distanceKm} (e.g. from a maps widget) to skip route estimation.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FareEstimateRequest {
    @NotNull
    private UUID operatorId;
    private UUID vehicleId;
    private VehicleCategory requestedCategory;
    @NotNull
    private RideServiceType serviceType;

    private Double pickupLat;
    private Double pickupLng;
    private Double destinationLat;
    private Double destinationLng;
    /** Optional explicit distance (km) overriding the route provider. */
    private BigDecimal distanceKm;

    private Instant scheduledAt;
    private Integer rentalHours;
    private Integer waitingMinutes;
    private BigDecimal tollAmount;
    @Size(max = 64)
    private String couponCode;
}
