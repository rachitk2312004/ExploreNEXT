package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.PropertyStatus;
import lombok.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Full hotel view for the owning partner / admin. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotelResponse {
    private UUID id;
    private UUID partnerId;
    private String name;
    private String description;
    private Integer starRating;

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
    private String website;
    private String gstNumber;
    private String panNumber;

    private String checkInTime;
    private String checkOutTime;
    private String cancellationPolicy;
    private String propertyRules;

    private List<String> amenities;
    private List<String> languages;
    private String logoUrl;
    private String coverImageUrl;

    private PropertyStatus status;
    private boolean featured;
    private String moderationNote;

    private int roomCount;
    private Double averageRating;
    private long reviewCount;

    private List<PropertyImageResponse> images;
    private List<HotelRoomResponse> rooms;

    private Instant createdAt;
    private Instant updatedAt;
}
