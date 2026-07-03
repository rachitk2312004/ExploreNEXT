package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.enums.InventoryType;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdateInventoryRequest {
    private String name;
    private String description;
    private InventoryType inventoryType;
    private InventoryStatus status;
    private String city;
    private String state;
    private String address;
    private Double latitude;
    private Double longitude;
    private BigDecimal basePrice;
    private Integer capacity;
    private String amenities;
    private String rules;
}
