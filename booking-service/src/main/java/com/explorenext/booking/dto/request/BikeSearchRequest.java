package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.BikeCategory;
import com.explorenext.booking.transport.enums.FuelType;
import com.explorenext.booking.transport.rental.RentalType;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BikeSearchRequest {
    @Size(max = 255) private String city;
    private BikeCategory category;
    private FuelType fuelType;
    private Boolean electricOnly;
    private Boolean helmetIncluded;
    private BigDecimal maxPrice;
    private Instant pickupAt;
    private Instant returnAt;
    @Size(max = 30) private String sort;
    @Min(0) private int page;
    @Min(1) @Max(50) private int size;
}
