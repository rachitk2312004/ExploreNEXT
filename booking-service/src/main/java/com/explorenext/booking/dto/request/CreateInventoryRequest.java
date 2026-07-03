package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.enums.InventoryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateInventoryRequest {
    @NotBlank
    private String name;
    private String description;
    @NotNull
    private InventoryType inventoryType;
    @NotBlank
    private String city;
    private String state;
    private String country;
    private String address;
    private Double latitude;
    private Double longitude;
    @NotNull
    @Positive
    private BigDecimal basePrice;
    private String currency;
    @Positive
    private Integer capacity;
    private String amenities;
    private String rules;
    private InventoryStatus status;
}
