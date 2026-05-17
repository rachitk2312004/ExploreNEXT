package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
public class AvailabilitySlotRequest {
    @NotNull
    private Instant slotStart;
    @NotNull
    private Instant slotEnd;
    @Positive
    private int totalUnits = 1;
    private BigDecimal priceOverride;
    private boolean blocked;
}
