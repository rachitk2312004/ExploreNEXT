package com.explorenext.booking.entity;

import com.explorenext.booking.enums.RideServiceType;
import com.explorenext.booking.enums.RideStatus;
import com.explorenext.booking.enums.VehicleCategory;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A taxi ride booking. Carries the requested trip, the assigned vehicle/driver, and the
 * full itemised fare (so the persisted charge always matches the quote). Vehicle/driver
 * assignment is conflict-checked against the ride's scheduled time window.
 */
@Entity
@Table(name = "taxi_bookings", indexes = {
        @Index(name = "idx_taxi_bookings_user", columnList = "user_id,created_at"),
        @Index(name = "idx_taxi_bookings_operator", columnList = "operator_id,created_at"),
        @Index(name = "idx_taxi_bookings_partner", columnList = "partner_id,created_at"),
        @Index(name = "idx_taxi_bookings_vehicle_time", columnList = "vehicle_id,scheduled_at"),
        @Index(name = "idx_taxi_bookings_driver_time", columnList = "driver_id,scheduled_at")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxiBooking extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "operator_id", nullable = false)
    private UUID operatorId;
    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;
    @Column(name = "vehicle_id")
    private UUID vehicleId;
    @Column(name = "driver_id")
    private UUID driverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "service_type", nullable = false)
    private RideServiceType serviceType = RideServiceType.CITY_RIDE;
    @Enumerated(EnumType.STRING)
    @Column(name = "requested_category")
    private VehicleCategory requestedCategory;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RideStatus status = RideStatus.REQUESTED;

    @Column(name = "pickup_address", nullable = false)
    private String pickupAddress;
    @Column(name = "pickup_lat")
    private Double pickupLat;
    @Column(name = "pickup_lng")
    private Double pickupLng;
    @Column(name = "destination_address")
    private String destinationAddress;
    @Column(name = "destination_lat")
    private Double destinationLat;
    @Column(name = "destination_lng")
    private Double destinationLng;

    /** Scheduled pickup time. For "ride now" this is the booking time. */
    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;
    @Column(name = "scheduled_now", nullable = false)
    private boolean scheduledNow = true;
    @Column(name = "passengers", nullable = false)
    private int passengers = 1;
    /** Booked hours for HOURLY_RENTAL service. */
    @Column(name = "rental_hours")
    private Integer rentalHours;

    @Column(name = "estimated_distance_km", precision = 10, scale = 2)
    private BigDecimal estimatedDistanceKm;
    @Column(name = "estimated_duration_minutes")
    private Integer estimatedDurationMinutes;

    // ── Fare breakdown (mirrors FareBreakdownResponse) ──
    @Column(nullable = false, length = 8)
    private String currency = "INR";
    @Column(name = "base_fare", precision = 14, scale = 2)
    private BigDecimal baseFare = BigDecimal.ZERO;
    @Column(name = "distance_fare", precision = 14, scale = 2)
    private BigDecimal distanceFare = BigDecimal.ZERO;
    @Column(name = "time_fare", precision = 14, scale = 2)
    private BigDecimal timeFare = BigDecimal.ZERO;
    @Column(name = "surge_multiplier", precision = 5, scale = 2)
    private BigDecimal surgeMultiplier = BigDecimal.ONE;
    @Column(name = "surge_amount", precision = 14, scale = 2)
    private BigDecimal surgeAmount = BigDecimal.ZERO;
    @Column(name = "night_charge", precision = 14, scale = 2)
    private BigDecimal nightCharge = BigDecimal.ZERO;
    @Column(name = "airport_charge", precision = 14, scale = 2)
    private BigDecimal airportCharge = BigDecimal.ZERO;
    @Column(name = "waiting_charge", precision = 14, scale = 2)
    private BigDecimal waitingCharge = BigDecimal.ZERO;
    @Column(name = "toll_amount", precision = 14, scale = 2)
    private BigDecimal tollAmount = BigDecimal.ZERO;
    @Column(name = "fare_subtotal", precision = 14, scale = 2)
    private BigDecimal fareSubtotal = BigDecimal.ZERO;
    @Column(name = "coupon_code", length = 64)
    private String couponCode;
    @Column(name = "coupon_amount", precision = 14, scale = 2)
    private BigDecimal couponAmount = BigDecimal.ZERO;
    @Column(name = "platform_fee", precision = 14, scale = 2)
    private BigDecimal platformFee = BigDecimal.ZERO;
    @Column(name = "tax_amount", precision = 14, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;
    @Column(name = "total_amount", precision = 14, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "guest_name")
    private String guestName;
    @Column(name = "guest_phone")
    private String guestPhone;
    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "accepted_at")
    private Instant acceptedAt;
    @Column(name = "assigned_at")
    private Instant assignedAt;
    @Column(name = "arriving_at")
    private Instant arrivingAt;
    @Column(name = "started_at")
    private Instant startedAt;
    @Column(name = "completed_at")
    private Instant completedAt;
    @Column(name = "cancelled_at")
    private Instant cancelledAt;
    @Column(name = "cancellation_reason", length = 512)
    private String cancellationReason;
    /** When an un-accepted REQUESTED ride auto-expires. */
    @Column(name = "request_expires_at")
    private Instant requestExpiresAt;
}
