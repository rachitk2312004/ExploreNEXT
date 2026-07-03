package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

/** Create / update payload for a hotel. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelUpsertRequest {
    @NotBlank
    @Size(max = 255)
    private String name;
    @Size(max = 5000)
    private String description;
    @Min(1) @Max(5)
    private Integer starRating;

    @Size(max = 512)
    private String addressLine1;
    @NotBlank
    @Size(max = 120)
    private String city;
    @Size(max = 120)
    private String state;
    @Size(max = 120)
    private String country;
    @Size(max = 20)
    private String pincode;
    private Double latitude;
    private Double longitude;
    @Size(max = 1024)
    private String mapsLink;

    @Size(max = 40)
    private String contactNumber;
    @Email
    @Size(max = 255)
    private String contactEmail;
    @Size(max = 512)
    private String website;
    @Size(max = 40)
    private String gstNumber;
    @Size(max = 20)
    private String panNumber;

    @Size(max = 20)
    private String checkInTime;
    @Size(max = 20)
    private String checkOutTime;
    @Size(max = 5000)
    private String cancellationPolicy;
    @Size(max = 5000)
    private String propertyRules;

    /** Amenity keys, e.g. ["WIFI","POOL"]. Unknown keys are rejected. */
    private List<String> amenities;
    /** Languages spoken at the property. */
    private List<String> languages;

    private String logoUrl;
    private String coverImageUrl;
}
