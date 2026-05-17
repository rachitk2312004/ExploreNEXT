package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.enums.InventoryType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class InventoryCardResponse {
    private UUID id;
    private String name;
    private String slug;
    private InventoryType inventoryType;
    private InventoryStatus status;
    private String city;
    private String state;
    private BigDecimal basePrice;
    private String currency;
    private int capacity;
    private String description;
    private String thumbnailUrl;
}
