package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusTripUpsertRequest {
    @NotNull
    private java.util.UUID routeId;
    @NotNull
    private java.util.UUID busId;
    @NotNull
    private Instant departureAt;
    @NotNull
    private Instant arrivalAt;
    @DecimalMin("0.0")
    private BigDecimal baseFare;
    @DecimalMin("0.0")
    private BigDecimal sleeperFare;
    @DecimalMin("0.0")
    private BigDecimal seaterFare;
    private RecurringTripRequest recurring;
}
