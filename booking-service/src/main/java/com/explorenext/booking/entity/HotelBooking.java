package com.explorenext.booking.entity;

import com.explorenext.booking.enums.HotelBookingStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A guest booking for a hotel room type over a date range. Holds inventory while
 * active and persists the full pricing breakdown captured at booking time so the
 * amounts never drift if room prices change later.
 */
@Entity
@Table(name = "hotel_bookings", indexes = {
        @Index(name = "idx_hotel_bookings_user", columnList = "user_id,created_at"),
        @Index(name = "idx_hotel_bookings_hotel", columnList = "hotel_id,created_at"),
        @Index(name = "idx_hotel_bookings_partner", columnList = "partner_id,created_at"),
        @Index(name = "idx_hotel_bookings_room_dates", columnList = "room_id,check_in,check_out")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelBooking extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "hotel_id", nullable = false)
    private UUID hotelId;
    @Column(name = "room_id", nullable = false)
    private UUID roomId;
    /** Denormalized owning partner for fast partner-scoped queries. */
    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HotelBookingStatus status = HotelBookingStatus.PENDING;

    @Column(name = "check_in", nullable = false)
    private LocalDate checkIn;
    @Column(name = "check_out", nullable = false)
    private LocalDate checkOut;
    @Column(nullable = false)
    private int nights;
    @Column(nullable = false)
    private int roomsCount = 1;
    @Column(nullable = false)
    private int guestCount = 1;
    @Column(nullable = false)
    private int extraBeds = 0;

    private String guestName;
    private String guestEmail;
    @Column(columnDefinition = "TEXT")
    private String notes;
    private String couponCode;

    @Column(nullable = false, length = 8)
    private String currency = "INR";

    // ── Pricing breakdown (captured at booking time) ────────────────────────
    @Column(precision = 14, scale = 2) private BigDecimal roomSubtotal = BigDecimal.ZERO;
    @Column(precision = 14, scale = 2) private BigDecimal discountAmount = BigDecimal.ZERO;
    @Column(precision = 14, scale = 2) private BigDecimal couponAmount = BigDecimal.ZERO;
    @Column(precision = 14, scale = 2) private BigDecimal extraGuestAmount = BigDecimal.ZERO;
    @Column(precision = 14, scale = 2) private BigDecimal extraBedAmount = BigDecimal.ZERO;
    @Column(precision = 14, scale = 2) private BigDecimal cleaningFee = BigDecimal.ZERO;
    @Column(precision = 14, scale = 2) private BigDecimal serviceFee = BigDecimal.ZERO;
    @Column(precision = 14, scale = 2) private BigDecimal platformFee = BigDecimal.ZERO;
    @Column(precision = 14, scale = 2) private BigDecimal taxAmount = BigDecimal.ZERO;
    @Column(precision = 14, scale = 2) private BigDecimal securityDeposit = BigDecimal.ZERO;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal totalAmount = BigDecimal.ZERO;

    private Instant confirmedAt;
    private Instant cancelledAt;
    private String cancellationReason;
    private Instant checkedInAt;
    private Instant checkedOutAt;
    /** When a PENDING hold expires if not confirmed. */
    private Instant holdExpiresAt;
}
