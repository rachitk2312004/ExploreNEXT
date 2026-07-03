package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.HouseType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Guest house search filters + sort + pagination (bound from query params). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HouseSearchRequest {
    private String city;
    private String country;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private Integer guests;
    private Integer minBedrooms;
    private Integer minBathrooms;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Double minRating;
    private HouseType propertyType;
    /** When true, only instant-book properties. */
    private Boolean instantBook;
    /** Comma-separated amenity keys; a house must contain all of them. */
    private String amenities;
    /** PRICE_ASC | PRICE_DESC | RATING | POPULARITY | NEWEST | FEATURED | DISTANCE */
    private String sort;
    private Double lat;
    private Double lng;
    private int page = 0;
    private int size = 12;
}
