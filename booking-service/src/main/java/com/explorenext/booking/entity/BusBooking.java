package com.explorenext.booking.entity;

import com.explorenext.booking.enums.BusBookingStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bus_bookings", indexes = {
        @Index(name = "idx_bus_bookings_user", columnList = "user_id,created_at"),
        @Index(name = "idx_bus_bookings_trip", columnList = "trip_id"),
        @Index(name = "idx_bus_bookings_operator", columnList = "operator_id,created_at")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusBooking extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private BusTrip trip;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private BusOperator operator;

    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BusBookingStatus status = BusBookingStatus.REQUESTED;

    private String boardingPoint;
    private String droppingPoint;
    @Column(name = "passenger_count", nullable = false)
    private int passengerCount = 1;

    @Column(nullable = false, length = 8)
    private String currency = "INR";
    @Column(name = "base_fare", nullable = false, precision = 14, scale = 2)
    private BigDecimal baseFare = BigDecimal.ZERO;
    @Column(name = "distance_fare", nullable = false, precision = 14, scale = 2)
    private BigDecimal distanceFare = BigDecimal.ZERO;
    @Column(name = "seat_class_surcharge", nullable = false, precision = 14, scale = 2)
    private BigDecimal seatClassSurcharge = BigDecimal.ZERO;
    @Column(name = "weekend_surcharge", nullable = false, precision = 14, scale = 2)
    private BigDecimal weekendSurcharge = BigDecimal.ZERO;
    @Column(name = "seasonal_surcharge", nullable = false, precision = 14, scale = 2)
    private BigDecimal seasonalSurcharge = BigDecimal.ZERO;
    @Column(name = "fare_subtotal", nullable = false, precision = 14, scale = 2)
    private BigDecimal fareSubtotal = BigDecimal.ZERO;
    private String couponCode;
    @Column(name = "coupon_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal couponAmount = BigDecimal.ZERO;
    @Column(name = "platform_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal platformFee = BigDecimal.ZERO;
    @Column(name = "tax_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;
    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    private String guestName;
    private String guestPhone;
    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;
    @Column(name = "boarded_at")
    private Instant boardedAt;
    @Column(name = "completed_at")
    private Instant completedAt;
    @Column(name = "cancelled_at")
    private Instant cancelledAt;
    @Column(name = "cancellation_reason")
    private String cancellationReason;
}
