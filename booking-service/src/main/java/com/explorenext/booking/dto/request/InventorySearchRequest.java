package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.InventoryType;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class InventorySearchRequest {
    private String city;
    private InventoryType type;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private int page = 0;
    private int size = 20;
}
