package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class AvailabilityCheckResponse {
    private UUID inventoryId;
    private boolean available;
    private int availableUnits;
    private BigDecimal estimatedTotal;
    private String message;
}
