package com.explorenext.booking.entity;

import com.explorenext.booking.enums.PropertyStatus;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "hotels", indexes = {
        @Index(name = "idx_hotels_partner", columnList = "partner_id"),
        @Index(name = "idx_hotels_city_status", columnList = "city,status")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hotel extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;

    @Column(nullable = false)
    private String name;
    @Column(columnDefinition = "TEXT")
    private String description;
    /** 1-5; null when unrated. */
    private Integer starRating;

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
    private String website;
    /** GST registration number. */
    private String gstNumber;
    /** PAN of the property owner / business. */
    private String panNumber;

    private String checkInTime;
    private String checkOutTime;
    @Column(columnDefinition = "TEXT")
    private String cancellationPolicy;
    @Column(columnDefinition = "TEXT")
    private String propertyRules;
    /** Comma-separated amenity keys, e.g. "WIFI,POOL,PARKING". */
    @Column(columnDefinition = "TEXT")
    private String amenities;
    /** Comma-separated language codes/names. */
    private String languagesSpoken;
    private String logoUrl;
    @Column(columnDefinition = "TEXT")
    private String coverImageUrl;
    /** Admin moderation note for the latest status change (rejection/suspension reason). */
    @Column(columnDefinition = "TEXT")
    private String moderationNote;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PropertyStatus status = PropertyStatus.DRAFT;
    @Column(nullable = false)
    private boolean featured = false;

    @OneToMany(mappedBy = "hotel", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<HotelRoom> rooms = new ArrayList<>();
}
