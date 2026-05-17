package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class BookingItemResponse {
    private UUID id;
    private UUID inventoryId;
    private String inventoryName;
    private int quantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;
}
