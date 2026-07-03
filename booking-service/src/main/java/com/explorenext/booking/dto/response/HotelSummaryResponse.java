package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.PropertyStatus;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Compact hotel card for search results / listings. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotelSummaryResponse {
    private UUID id;
    private String name;
    private String city;
    private String country;
    private Integer starRating;
    private String thumbnailUrl;
    private List<String> amenities;
    private BigDecimal startingPrice;
    private String currency;
    private Double averageRating;
    private long reviewCount;
    private boolean featured;
    private PropertyStatus status;
    private Double distanceKm;
    private java.time.Instant createdAt;
}
