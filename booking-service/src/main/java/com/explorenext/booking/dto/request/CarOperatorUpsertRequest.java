package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CarOperatorUpsertRequest {
    @NotBlank @Size(max = 255) private String name;
    @Size(max = 4000) private String description;
    private List<String> operatingCities;
    @NotBlank @Size(max = 255) private String baseCity;
    @Size(max = 120) private String country;
    @Size(max = 120) private String businessHours;
    @Size(max = 40) private String contactNumber;
    @Email @Size(max = 255) private String contactEmail;
    @Size(max = 64) private String gstNumber;
    @Size(max = 120) private String licenseNumber;
    @Size(max = 120) private String insuranceNumber;
    @Size(max = 8) private String currency;
    private BigDecimal hourlyRate, dailyRate, weeklyRate, monthlyRate;
    private BigDecimal weekendSurchargePercent, seasonalMultiplier;
    private BigDecimal airportPickupSurcharge, airportReturnSurcharge, insuranceFeeFlat;
    private BigDecimal depositAmount, depositPercent, lateFeePerHour, damageFeeFlat;
    private String fuelPolicy;
    private Integer includedKmPerDay;
    private BigDecimal extraKmRate, platformFeePercent, gstPercent;
    @Size(max = 1000) private String coverImageUrl;
}
