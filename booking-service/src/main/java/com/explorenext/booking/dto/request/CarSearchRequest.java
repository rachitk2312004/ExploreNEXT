package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.CarCategory;
import com.explorenext.booking.transport.enums.FuelType;
import com.explorenext.booking.transport.enums.TransmissionType;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CarSearchRequest {
    @Size(max = 255) private String city;
    private CarCategory category;
    private FuelType fuelType;
    private TransmissionType transmission;
    private Boolean electricOnly;
    @Min(1) private Integer minSeats;
    private BigDecimal maxPrice;
    private Instant pickupAt;
    private Instant returnAt;
    @Size(max = 30) private String sort;
    @Min(0) private int page;
    @Min(1) @Max(50) private int size;
}
