package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.HostelGenderPolicy;
import com.explorenext.booking.enums.PropertyStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Compact hostel card for search results / listings. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HostelSummaryResponse {
    private UUID id;
    private String name;
    private String city;
    private String country;
    private HostelGenderPolicy genderPolicy;
    private String thumbnailUrl;
    private List<String> amenities;
    private BigDecimal startingPrice;
    private String currency;
    private Double averageRating;
    private long reviewCount;
    private boolean featured;
    private boolean hasDorms;
    private boolean hasPrivateRooms;
    private PropertyStatus status;
    private Double distanceKm;
    private Instant createdAt;
}
