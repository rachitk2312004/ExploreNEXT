package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusOperatorUpsertRequest {
    @NotBlank @Size(max = 255)
    private String name;
    @Size(max = 4000)
    private String description;
    private List<String> operatingRegions;
    @NotBlank @Size(max = 255)
    private String baseRegion;
    @Size(max = 120)
    private String country;
    @Size(max = 40)
    private String contactNumber;
    @Email @Size(max = 255)
    private String contactEmail;
    @Size(max = 64)
    private String gstNumber;
    @Size(max = 120)
    private String licenseNumber;
    @Size(max = 120)
    private String insuranceNumber;
    @Size(max = 8)
    private String currency;
    @DecimalMin("0.0")
    private BigDecimal baseFare;
    @DecimalMin("0.0")
    private BigDecimal perKmRate;
    @DecimalMin("0.0") @DecimalMax("100.0")
    private BigDecimal weekendSurchargePercent;
    @DecimalMin("1.0") @DecimalMax("5.0")
    private BigDecimal seasonalMultiplier;
    @DecimalMin("0.0") @DecimalMax("100.0")
    private BigDecimal platformFeePercent;
    @DecimalMin("0.0") @DecimalMax("100.0")
    private BigDecimal gstPercent;
    @Size(max = 1000)
    private String coverImageUrl;
}
