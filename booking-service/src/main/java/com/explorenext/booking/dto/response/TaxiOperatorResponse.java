package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.PropertyStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxiOperatorResponse {
    private UUID id;
    private UUID partnerId;
    private String name;
    private String description;
    private List<String> operatingCities;
    private String baseCity;
    private String country;
    private String operatingHours;
    private String contactNumber;
    private String contactEmail;
    private String gstNumber;
    private String licenseNumber;
    private String insuranceNumber;
    private Double latitude;
    private Double longitude;
    private String currency;
    private BigDecimal nightSurchargePercent;
    private int nightStartHour;
    private int nightEndHour;
    private BigDecimal airportSurcharge;
    private BigDecimal waitingChargePerMinute;
    private BigDecimal surgeMultiplier;
    private BigDecimal minimumFare;
    private boolean instantBook;
    private String coverImageUrl;
    private PropertyStatus status;
    private boolean featured;
    private String moderationNote;

    private long vehicleCount;
    private long driverCount;
    private Double averageRating;
    private long reviewCount;
    private List<PropertyImageResponse> images;
    private Instant createdAt;
    private Instant updatedAt;
}
