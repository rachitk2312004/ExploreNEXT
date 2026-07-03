package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.enums.InventoryType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class InventoryDetailResponse {
    private UUID id;
    private UUID partnerId;
    private String name;
    private String slug;
    private String description;
    private InventoryType inventoryType;
    private InventoryStatus status;
    private String city;
    private String state;
    private String country;
    private String address;
    private Double latitude;
    private Double longitude;
    private BigDecimal basePrice;
    private String currency;
    private int capacity;
    private String amenities;
    private String rules;
    private List<InventoryMediaResponse> media;
    private List<AvailabilitySlotResponse> availability;
}
