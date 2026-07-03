package com.explorenext.booking.entity;

import com.explorenext.booking.enums.HostelGenderPolicy;
import com.explorenext.booking.enums.PropertyStatus;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "hostels", indexes = {
        @Index(name = "idx_hostels_partner", columnList = "partner_id"),
        @Index(name = "idx_hostels_city_status", columnList = "city,status")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hostel extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;

    @Column(nullable = false)
    private String name;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HostelGenderPolicy genderPolicy = HostelGenderPolicy.MIXED;

    private String addressLine1;
    @Column(nullable = false)
    private String city;
    private String state;
    @Column(nullable = false)
    private String country = "India";
    private String pincode;
    private Double latitude;
    private Double longitude;
    private String mapsLink;

    private String contactNumber;
    private String contactEmail;
    private String receptionHours;
    private String checkInTime;
    private String checkOutTime;
    @Column(columnDefinition = "TEXT")
    private String cancellationPolicy;
    @Column(columnDefinition = "TEXT")
    private String houseRules;
    /** Comma-separated amenity keys (LOCKERS, KITCHEN, WIFI, COMMON_AREA, ...). */
    @Column(columnDefinition = "TEXT")
    private String amenities;
    private String coverImageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PropertyStatus status = PropertyStatus.DRAFT;
    @Column(nullable = false)
    private boolean featured = false;
    @Column(columnDefinition = "TEXT")
    private String moderationNote;

    @OneToMany(mappedBy = "hostel", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<HostelDorm> dorms = new ArrayList<>();

    @OneToMany(mappedBy = "hostel", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<HostelPrivateRoom> privateRooms = new ArrayList<>();
}
