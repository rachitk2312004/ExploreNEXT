package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/** Create / update payload for a hotel room type. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelRoomUpsertRequest {
    @NotBlank
    @Size(max = 255)
    private String name;
    @Size(max = 120)
    private String category;
    @Size(max = 5000)
    private String description;

    @Min(1) @Max(30)
    private int adults = 2;
    @Min(0) @Max(30)
    private int children = 0;
    @Min(1) @Max(60)
    private int maxGuests = 2;
    @Min(1) @Max(20)
    private int beds = 1;
    @Min(0) @Max(20)
    private int bathrooms = 1;
    @Min(0)
    private Integer areaSqft;
    private boolean smokingAllowed = false;

    @Size(max = 8)
    private String currency;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal basePrice;
    @DecimalMin("0.0")
    private BigDecimal weekendPrice;
    @DecimalMin("0.0")
    private BigDecimal seasonalPrice;
    @DecimalMin("0.0")
    private BigDecimal extraBedPrice;
    @DecimalMin("0.0")
    private BigDecimal extraGuestPrice;
    @DecimalMin("0.0")
    private BigDecimal securityDeposit;
    @DecimalMin("0.0") @DecimalMax("100.0")
    private BigDecimal discountPercent;

    @Min(1)
    private int quantity = 1;
    @Min(1)
    private int minStayNights = 1;
    @Min(1)
    private Integer maxStayNights;

    private List<String> amenities;
    private Boolean visible;
}
