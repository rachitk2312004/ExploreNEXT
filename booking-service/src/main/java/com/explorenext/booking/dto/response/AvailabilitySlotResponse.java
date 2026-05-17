package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class AvailabilitySlotResponse {
    private UUID id;
    private Instant slotStart;
    private Instant slotEnd;
    private int totalUnits;
    private int bookedUnits;
    private int availableUnits;
    private BigDecimal priceOverride;
    private boolean blocked;
}
