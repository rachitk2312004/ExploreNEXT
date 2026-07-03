package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/** Create/update a taxi operator business profile and operator-level fare policy. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxiOperatorUpsertRequest {
    @NotBlank
    @Size(max = 255)
    private String name;
    @Size(max = 4000)
    private String description;
    private List<String> operatingCities;
    @NotBlank
    @Size(max = 255)
    private String baseCity;
    @Size(max = 120)
    private String country;
    @Size(max = 120)
    private String operatingHours;
    @Size(max = 40)
    private String contactNumber;
    @Email
    @Size(max = 255)
    private String contactEmail;
    @Size(max = 64)
    private String gstNumber;
    @Size(max = 120)
    private String licenseNumber;
    @Size(max = 120)
    private String insuranceNumber;
    private Double latitude;
    private Double longitude;
    @Size(max = 8)
    private String currency;

    @DecimalMin("0.0")
    @DecimalMax("500.0")
    private BigDecimal nightSurchargePercent;
    @Min(0)
    @Max(23)
    private int nightStartHour;
    @Min(0)
    @Max(23)
    private int nightEndHour;
    @DecimalMin("0.0")
    private BigDecimal airportSurcharge;
    @DecimalMin("0.0")
    private BigDecimal waitingChargePerMinute;
    @DecimalMin("1.0")
    @DecimalMax("10.0")
    private BigDecimal surgeMultiplier;
    @DecimalMin("0.0")
    private BigDecimal minimumFare;
    private boolean instantBook;
    @Size(max = 1000)
    private String coverImageUrl;
}
