package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.HouseType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/** Create / update payload for a local house / homestay. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HouseUpsertRequest {
    @NotBlank
    @Size(max = 255)
    private String name;
    @Size(max = 5000)
    private String description;
    @NotNull
    private HouseType houseType;

    @Min(0)
    private int bedrooms = 1;
    @Min(0)
    private int bathrooms = 1;
    @Min(0)
    private int beds = 1;
    @Min(1)
    private int maxGuests = 2;
    @Min(1)
    private int baseGuests = 1;

    private boolean kitchen;
    private boolean parking;
    private boolean wifi;
    private boolean airConditioning;
    private boolean petFriendly;
    @Size(max = 5000)
    private String houseRules;

    /** Amenity keys, e.g. ["WIFI","KITCHEN"]. Unknown keys are auto-registered. */
    private List<String> amenities;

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
    @Size(max = 40)
    private String checkInTime;
    @Size(max = 40)
    private String checkOutTime;
    @Size(max = 5000)
    private String cancellationPolicy;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal basePrice;
    @DecimalMin("0.0")
    private BigDecimal weekendPrice;
    @DecimalMin("0.0")
    private BigDecimal cleaningFee;
    @DecimalMin("0.0")
    private BigDecimal securityDeposit;
    @DecimalMin("0.0")
    private BigDecimal extraGuestFee;
    @DecimalMin("0.0")
    @DecimalMax("100.0")
    private BigDecimal discountPercent;
    @Size(max = 8)
    private String currency;

    @Min(1)
    private int minStayNights = 1;
    @Min(1)
    private Integer maxStayNights;
    private boolean instantBook;

    private String coverImageUrl;
}
