package com.explorenext.booking.entity;

import com.explorenext.booking.enums.HouseType;
import com.explorenext.booking.enums.PropertyStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * A whole-property local house / homestay listing. Booked in its entirety for a
 * date range (no per-room inventory). Reuses the shared property image, review,
 * seasonal-pricing, moderation, featured-listing, and refund platform modules.
 */
@Entity
@Table(name = "houses", indexes = {
        @Index(name = "idx_houses_partner", columnList = "partner_id"),
        @Index(name = "idx_houses_city_status", columnList = "city,status")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class House extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;

    @Column(nullable = false)
    private String name;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(name = "house_type", nullable = false)
    private HouseType houseType = HouseType.ENTIRE_HOUSE;

    @Column(nullable = false)
    private int bedrooms = 1;
    @Column(nullable = false)
    private int bathrooms = 1;
    @Column(nullable = false)
    private int beds = 1;
    @Column(nullable = false)
    private int maxGuests = 2;
    /** Guests included in the base price; extras incur the extra-guest fee. */
    @Column(name = "base_guests", nullable = false)
    private int baseGuests = 1;

    @Column(nullable = false)
    private boolean kitchen = false;
    @Column(nullable = false)
    private boolean parking = false;
    @Column(nullable = false)
    private boolean wifi = false;
    @Column(nullable = false)
    private boolean airConditioning = false;
    @Column(nullable = false)
    private boolean petFriendly = false;
    @Column(columnDefinition = "TEXT")
    private String houseRules;

    /** Master amenity keys (CSV) shared with the amenity catalog/filters. */
    @Column(columnDefinition = "TEXT")
    private String amenities;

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
    /** Free-form check-in / check-out window, e.g. "From 14:00". */
    private String checkInTime;
    private String checkOutTime;
    @Column(columnDefinition = "TEXT")
    private String cancellationPolicy;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal basePrice;
    @Column(precision = 14, scale = 2)
    private BigDecimal weekendPrice;
    @Column(precision = 14, scale = 2)
    private BigDecimal seasonalPrice;
    @Column(precision = 14, scale = 2)
    private BigDecimal cleaningFee;
    @Column(precision = 14, scale = 2)
    private BigDecimal securityDeposit;
    @Column(precision = 14, scale = 2)
    private BigDecimal extraGuestFee;
    @Column(name = "discount_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal discountPercent = BigDecimal.ZERO;
    @Column(nullable = false, length = 8)
    private String currency = "INR";

    @Column(nullable = false)
    private int minStayNights = 1;
    private Integer maxStayNights;
    /** When true, bookings auto-confirm without partner action. */
    @Column(name = "instant_book", nullable = false)
    private boolean instantBook = false;

    private String coverImageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PropertyStatus status = PropertyStatus.DRAFT;
    @Column(nullable = false)
    private boolean featured = false;
    @Column(columnDefinition = "TEXT")
    private String moderationNote;
}
