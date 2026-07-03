package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.HouseType;
import com.explorenext.booking.enums.PropertyStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Full house view for the owning partner / admin. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseResponse {
    private UUID id;
    private UUID partnerId;
    private String name;
    private String description;
    private HouseType houseType;

    private int bedrooms;
    private int bathrooms;
    private int beds;
    private int maxGuests;
    private int baseGuests;

    private boolean kitchen;
    private boolean parking;
    private boolean wifi;
    private boolean airConditioning;
    private boolean petFriendly;
    private String houseRules;
    private List<String> amenities;

    private String addressLine1;
    private String city;
    private String state;
    private String country;
    private String pincode;
    private Double latitude;
    private Double longitude;
    private String mapsLink;

    private String contactNumber;
    private String contactEmail;
    private String checkInTime;
    private String checkOutTime;
    private String cancellationPolicy;

    private BigDecimal basePrice;
    private BigDecimal weekendPrice;
    private BigDecimal cleaningFee;
    private BigDecimal securityDeposit;
    private BigDecimal extraGuestFee;
    private BigDecimal discountPercent;
    private String currency;
    private int minStayNights;
    private Integer maxStayNights;
    private boolean instantBook;

    private String coverImageUrl;
    private PropertyStatus status;
    private boolean featured;
    private String moderationNote;

    private Double averageRating;
    private long reviewCount;

    private List<PropertyImageResponse> images;

    private Instant createdAt;
    private Instant updatedAt;
}
