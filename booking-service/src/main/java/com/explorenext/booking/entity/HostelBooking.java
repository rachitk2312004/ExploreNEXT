package com.explorenext.booking.entity;

import com.explorenext.booking.enums.HostelBookingType;
import com.explorenext.booking.enums.HostelGenderPolicy;
import com.explorenext.booking.enums.HotelBookingStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A guest booking for one-or-more dorm beds or a private room over a date range.
 * Reuses {@link HotelBookingStatus} for a shared lifecycle. Per-bed inventory is
 * held in {@code hostel_availability} keyed by this booking id; private-room
 * inventory is derived from active overlapping bookings (no counter to drift).
 */
@Entity
@Table(name = "hostel_bookings", indexes = {
        @Index(name = "idx_hostel_bookings_user", columnList = "user_id,created_at"),
        @Index(name = "idx_hostel_bookings_hostel", columnList = "hostel_id,created_at"),
        @Index(name = "idx_hostel_bookings_partner", columnList = "partner_id,created_at"),
        @Index(name = "idx_hostel_bookings_room_dates", columnList = "private_room_id,check_in,check_out")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelBooking extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "hostel_id", nullable = false)
    private UUID hostelId;
    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_type", nullable = false, length = 20)
    private HostelBookingType bookingType;

    /** Set when booking dorm beds. */
    @Column(name = "dorm_id")
    private UUID dormId;
    /** Set when booking a private room. */
    @Column(name = "private_room_id")
    private UUID privateRoomId;

    /** Comma-separated bed ids held by this booking (BED bookings). */
    @Column(columnDefinition = "TEXT")
    private String bedIds;
    @Column(nullable = false)
    private int bedsCount = 0;
    @Column(nullable = false)
    private int roomsCount = 0;

    /** Guest gender used to enforce a dorm's gender policy. */
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private HostelGenderPolicy guestGender;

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
    private int guestCount = 1;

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
