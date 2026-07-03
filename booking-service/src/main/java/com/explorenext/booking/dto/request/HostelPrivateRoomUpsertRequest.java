package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.HostelRoomType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/** Create / update payload for a hostel private room. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelPrivateRoomUpsertRequest {
    @NotBlank
    @Size(max = 255)
    private String name;
    @Size(max = 5000)
    private String description;
    @NotNull
    private HostelRoomType roomType;
    @Min(1) @Max(20)
    private int maxGuests = 2;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal basePrice;
    @DecimalMin("0.0")
    private BigDecimal weekendPrice;
    @DecimalMin("0.0")
    private BigDecimal seasonalPrice;
    @DecimalMin("0.0") @DecimalMax("100.0")
    private BigDecimal discountPercent;
    @Size(max = 8)
    private String currency;
    @Min(1)
    private int quantity = 1;
    @Min(1)
    private int minStayNights = 1;
    @Min(1)
    private Integer maxStayNights;

    private List<String> amenities;
    private Boolean visible;
}
