package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.HostelGenderPolicy;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

/** Create / update payload for a hostel. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelUpsertRequest {
    @NotBlank
    @Size(max = 255)
    private String name;
    @Size(max = 5000)
    private String description;
    private HostelGenderPolicy genderPolicy;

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
    @Size(max = 120)
    private String receptionHours;
    @Size(max = 20)
    private String checkInTime;
    @Size(max = 20)
    private String checkOutTime;
    @Size(max = 5000)
    private String cancellationPolicy;
    @Size(max = 5000)
    private String houseRules;

    /** Amenity keys, e.g. ["WIFI","LOCKERS"]. Unknown keys are auto-registered. */
    private List<String> amenities;
    private String coverImageUrl;
}
