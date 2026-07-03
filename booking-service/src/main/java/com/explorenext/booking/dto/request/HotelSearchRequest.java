package com.explorenext.booking.dto.request;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Guest hotel search filters + sort + pagination (bound from query params). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelSearchRequest {
    private String city;
    private String country;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private Integer guests;
    private Integer rooms;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer minStar;
    /** Comma-separated amenity keys; a hotel must contain all of them. */
    private String amenities;
    /** PRICE_ASC | PRICE_DESC | RATING | POPULARITY | NEWEST | DISTANCE */
    private String sort;
    /** For DISTANCE sort. */
    private Double lat;
    private Double lng;
    private int page = 0;
    private int size = 12;
}
