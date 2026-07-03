package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.HostelGenderPolicy;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/** Create / update payload for a hostel dorm. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelDormUpsertRequest {
    @NotBlank
    @Size(max = 255)
    private String name;
    @Size(max = 5000)
    private String description;
    @NotNull
    private HostelGenderPolicy genderPolicy;
    @Min(1) @Max(60)
    private int capacity = 4;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal pricePerBed;
    @DecimalMin("0.0")
    private BigDecimal weekendPrice;
    @DecimalMin("0.0")
    private BigDecimal seasonalPrice;
    @DecimalMin("0.0") @DecimalMax("100.0")
    private BigDecimal discountPercent;
    @Size(max = 8)
    private String currency;
    @Min(1)
    private int minStayNights = 1;
    @Min(1)
    private Integer maxStayNights;

    private List<String> amenities;
    /** When true, beds are auto-generated up to capacity if none exist yet. */
    private Boolean autoGenerateBeds;
    private Boolean visible;
}
