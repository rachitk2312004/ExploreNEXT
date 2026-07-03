package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.enums.VehicleCategory;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Compact operator card for guest search results. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxiOperatorSummaryResponse {
    private UUID id;
    private String name;
    private String baseCity;
    private String country;
    private List<String> operatingCities;
    private List<VehicleCategory> categories;
    private int maxSeats;
    private BigDecimal startingPerKmRate;
    private String currency;
    private String thumbnailUrl;
    private Double averageRating;
    private long reviewCount;
    private long availableDrivers;
    private boolean featured;
    private PropertyStatus status;
    private Double distanceKm;
    private Instant createdAt;
}
