package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.PropertyStatus;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BikeOperatorResponse {
    private UUID id;
    private UUID partnerId;
    private String name, description, baseCity, country, businessHours;
    private List<String> operatingLocations;
    private String contactNumber, contactEmail, gstNumber, licenseNumber, insuranceNumber;
    private String currency, fuelPolicy, coverImageUrl, moderationNote;
    private BigDecimal hourlyRate, halfDayRate, fullDayRate, weeklyRate, monthlyRate;
    private BigDecimal weekendSurchargePercent, seasonalMultiplier, depositAmount, depositPercent;
    private BigDecimal lateFeePerHour, damageFeeFlat, extraKmRate, platformFeePercent, gstPercent;
    private int includedKmPerDay;
    private PropertyStatus status;
    private boolean featured;
    private long bikeCount;
    private Double averageRating;
    private long reviewCount;
    private List<PropertyImageResponse> images;
    private Instant createdAt, updatedAt;
}
