package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.PropertyStatus;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CarOperatorResponse {
    private UUID id, partnerId;
    private String name, description, baseCity, country, businessHours;
    private List<String> operatingCities;
    private String contactNumber, contactEmail, gstNumber, licenseNumber, insuranceNumber;
    private String currency, fuelPolicy, coverImageUrl, moderationNote;
    private BigDecimal hourlyRate, dailyRate, weeklyRate, monthlyRate;
    private BigDecimal weekendSurchargePercent, seasonalMultiplier;
    private BigDecimal airportPickupSurcharge, airportReturnSurcharge, insuranceFeeFlat;
    private BigDecimal depositAmount, depositPercent, lateFeePerHour, damageFeeFlat, extraKmRate;
    private BigDecimal platformFeePercent, gstPercent;
    private int includedKmPerDay;
    private PropertyStatus status;
    private boolean featured;
    private long carCount;
    private Double averageRating;
    private long reviewCount;
    private List<PropertyImageResponse> images;
    private Instant createdAt, updatedAt;
}
