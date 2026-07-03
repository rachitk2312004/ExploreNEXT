package com.explorenext.booking.entity;

import com.explorenext.booking.enums.HotelBookingStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A guest booking for an entire house/homestay over a date range. Reuses
 * {@link HotelBookingStatus} for a shared lifecycle. Inventory is held as
 * {@code house_calendar} rows keyed by this booking id, so cancellation/expiry
 * releases the dates automatically.
 */
@Entity
@Table(name = "house_bookings", indexes = {
        @Index(name = "idx_house_bookings_user", columnList = "user_id,created_at"),
        @Index(name = "idx_house_bookings_house", columnList = "house_id,created_at"),
        @Index(name = "idx_house_bookings_partner", columnList = "partner_id,created_at"),
        @Index(name = "idx_house_bookings_house_dates", columnList = "house_id,check_in,check_out")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HouseBooking extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "house_id", nullable = false)
    private UUID houseId;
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
    @Column(precision = 14, scale = 2) private BigDecimal extraGuestAmount = BigDecimal.ZERO;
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
