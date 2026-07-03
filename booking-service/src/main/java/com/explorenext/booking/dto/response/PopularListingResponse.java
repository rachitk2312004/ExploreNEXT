package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class PopularListingResponse {
    private UUID inventoryId;
    private String name;
    private long bookingCount;
    private BigDecimal revenue;
}
