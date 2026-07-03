package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.HostelGenderPolicy;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Guest hostel search filters + sort + pagination (bound from query params). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelSearchRequest {
    private String city;
    private String country;
    private HostelGenderPolicy gender;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private Integer guests;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Double minRating;
    /** When true, only hostels with dorm beds. */
    private Boolean dorm;
    /** When true, only hostels with private rooms. */
    private Boolean privateRoom;
    /** Comma-separated amenity keys; a hostel must contain all of them. */
    private String amenities;
    /** PRICE_ASC | PRICE_DESC | RATING | POPULARITY | NEWEST | DISTANCE */
    private String sort;
    private Double lat;
    private Double lng;
    private int page = 0;
    private int size = 12;
}
