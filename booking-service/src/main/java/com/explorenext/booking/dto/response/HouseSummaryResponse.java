package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.HouseType;
import com.explorenext.booking.enums.PropertyStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Compact house card for search results / listings. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseSummaryResponse {
    private UUID id;
    private String name;
    private String city;
    private String country;
    private HouseType houseType;
    private String thumbnailUrl;
    private List<String> amenities;
    private int bedrooms;
    private int bathrooms;
    private int beds;
    private int maxGuests;
    private BigDecimal startingPrice;
    private String currency;
    private Double averageRating;
    private long reviewCount;
    private boolean featured;
    private boolean instantBook;
    private PropertyStatus status;
    private Double distanceKm;
    private Instant createdAt;
}
