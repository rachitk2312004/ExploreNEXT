package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.HostelGenderPolicy;
import com.explorenext.booking.enums.PropertyStatus;
import lombok.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Full hostel view for the owning partner / admin. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HostelResponse {
    private UUID id;
    private UUID partnerId;
    private String name;
    private String description;
    private HostelGenderPolicy genderPolicy;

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
    private String receptionHours;
    private String checkInTime;
    private String checkOutTime;
    private String cancellationPolicy;
    private String houseRules;

    private List<String> amenities;
    private String coverImageUrl;

    private PropertyStatus status;
    private boolean featured;
    private String moderationNote;

    private int dormCount;
    private int privateRoomCount;
    private int bedCount;
    private Double averageRating;
    private long reviewCount;

    private List<PropertyImageResponse> images;
    private List<HostelDormResponse> dorms;
    private List<HostelPrivateRoomResponse> privateRooms;

    private Instant createdAt;
    private Instant updatedAt;
}
