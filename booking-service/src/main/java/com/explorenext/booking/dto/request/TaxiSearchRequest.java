package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.RideServiceType;
import com.explorenext.booking.enums.VehicleCategory;
import lombok.*;

/** Guest taxi search filters (bound from query params via @ModelAttribute). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxiSearchRequest {
    /** Pickup city (matched against the operator's serving cities). */
    private String city;
    private String country;
    private RideServiceType serviceType;
    private VehicleCategory category;
    private Integer minSeats;
    private Double minRating;
    /** Only operators that currently have an available driver + active vehicle. */
    private Boolean availableOnly;
    private Double lat;
    private Double lng;

    @Builder.Default
    private String sort = "FEATURED";
    @Builder.Default
    private int page = 0;
    @Builder.Default
    private int size = 12;
}
