package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.PropertyStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BusOperatorResponse {
    private UUID id;
    private UUID partnerId;
    private String name;
    private String description;
    private List<String> operatingRegions;
    private String baseRegion;
    private String country;
    private String contactNumber;
    private String contactEmail;
    private String gstNumber;
    private String licenseNumber;
    private String insuranceNumber;
    private String currency;
    private BigDecimal baseFare;
    private BigDecimal perKmRate;
    private BigDecimal weekendSurchargePercent;
    private BigDecimal seasonalMultiplier;
    private BigDecimal platformFeePercent;
    private BigDecimal gstPercent;
    private String coverImageUrl;
    private PropertyStatus status;
    private boolean featured;
    private String moderationNote;
    private long busCount;
    private long routeCount;
    private Double averageRating;
    private long reviewCount;
    private List<PropertyImageResponse> images;
    private Instant createdAt;
    private Instant updatedAt;
}
