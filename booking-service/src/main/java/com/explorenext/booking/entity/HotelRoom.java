package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "hotel_rooms", indexes = {
        @Index(name = "idx_hotel_rooms_hotel", columnList = "hotel_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelRoom extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    @Column(nullable = false)
    private String name;
    /** Free-text category, e.g. "Deluxe", "Suite". */
    private String category;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(nullable = false)
    private int adults = 2;
    @Column(nullable = false)
    private int children = 0;
    @Column(nullable = false)
    private int maxGuests = 2;
    @Column(nullable = false)
    private int beds = 1;
    @Column(nullable = false)
    private int bathrooms = 1;
    /** Floor area in square feet (optional). */
    private Integer areaSqft;
    @Column(nullable = false)
    private boolean smokingAllowed = false;

    @Column(nullable = false, length = 8)
    private String currency = "INR";

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal basePrice;
    @Column(precision = 14, scale = 2)
    private BigDecimal weekendPrice;
    @Column(precision = 14, scale = 2)
    private BigDecimal seasonalPrice;
    @Column(precision = 14, scale = 2)
    private BigDecimal extraBedPrice;
    /** Per-night charge for each guest beyond the room's max occupancy. */
    @Column(precision = 14, scale = 2)
    private BigDecimal extraGuestPrice;
    /** Refundable security deposit collected at booking (optional). */
    @Column(precision = 14, scale = 2)
    private BigDecimal securityDeposit;
    /** Percentage discount applied to the effective nightly price (0-100). */
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal discountPercent = BigDecimal.ZERO;

    /** Total rooms of this type. */
    @Column(nullable = false)
    private int quantity = 1;
    /** Base availability before per-date overrides/bookings. */
    @Column(nullable = false)
    private int availableQuantity = 1;

    @Column(nullable = false)
    private int minStayNights = 1;
    private Integer maxStayNights;

    /** Comma-separated amenity keys. */
    @Column(columnDefinition = "TEXT")
    private String amenities;
    /** Guest-facing visibility toggle (hidden rooms stay bookable for existing holds but not searchable). */
    @Column(nullable = false)
    private boolean visible = true;
    /** False once archived/soft-removed by the partner. */
    @Column(nullable = false)
    private boolean active = true;
}
