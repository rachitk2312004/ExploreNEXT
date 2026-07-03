package com.explorenext.booking.entity;

import com.explorenext.booking.enums.BikeBookingStatus;
import com.explorenext.booking.transport.rental.RentalType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bike_bookings", indexes = {
        @Index(name = "idx_bike_bookings_user", columnList = "user_id,created_at"),
        @Index(name = "idx_bike_bookings_bike_time", columnList = "bike_id,pickup_at,return_at"),
        @Index(name = "idx_bike_bookings_operator", columnList = "operator_id,created_at")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BikeBooking extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bike_id", nullable = false)
    private Bike bike;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private BikeRentalOperator operator;

    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "rental_type", nullable = false)
    private RentalType rentalType = RentalType.FULL_DAY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BikeBookingStatus status = BikeBookingStatus.REQUESTED;

    private String pickupLocation;
    private String returnLocation;
    @Column(name = "pickup_at", nullable = false)
    private Instant pickupAt;
    @Column(name = "return_at", nullable = false)
    private Instant returnAt;
    @Column(name = "actual_return_at")
    private Instant actualReturnAt;

    @Column(nullable = false, length = 8)
    private String currency = "INR";
    @Column(name = "base_rental", nullable = false, precision = 14, scale = 2)
    private BigDecimal baseRental = BigDecimal.ZERO;
    @Column(name = "weekend_surcharge", nullable = false, precision = 14, scale = 2)
    private BigDecimal weekendSurcharge = BigDecimal.ZERO;
    @Column(name = "seasonal_surcharge", nullable = false, precision = 14, scale = 2)
    private BigDecimal seasonalSurcharge = BigDecimal.ZERO;
    @Column(name = "extra_km_charge", nullable = false, precision = 14, scale = 2)
    private BigDecimal extraKmCharge = BigDecimal.ZERO;
    @Column(name = "fare_subtotal", nullable = false, precision = 14, scale = 2)
    private BigDecimal fareSubtotal = BigDecimal.ZERO;
    private String couponCode;
    @Column(name = "coupon_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal couponAmount = BigDecimal.ZERO;
    @Column(name = "platform_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal platformFee = BigDecimal.ZERO;
    @Column(name = "tax_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;
    @Column(name = "deposit_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal depositAmount = BigDecimal.ZERO;
    @Column(name = "late_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal lateFee = BigDecimal.ZERO;
    @Column(name = "damage_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal damageFee = BigDecimal.ZERO;
    @Column(name = "fuel_charge", nullable = false, precision = 14, scale = 2)
    private BigDecimal fuelCharge = BigDecimal.ZERO;
    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "odometer_pickup")
    private Integer odometerPickup;
    @Column(name = "odometer_return")
    private Integer odometerReturn;
    @Column(name = "fuel_level_pickup")
    private String fuelLevelPickup;
    @Column(name = "fuel_level_return")
    private String fuelLevelReturn;
    @Column(name = "pickup_inspection_json", columnDefinition = "TEXT")
    private String pickupInspectionJson;
    @Column(name = "return_inspection_json", columnDefinition = "TEXT")
    private String returnInspectionJson;
    @Column(name = "damage_notes", columnDefinition = "TEXT")
    private String damageNotes;

    private String guestName;
    private String guestPhone;
    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;
    @Column(name = "picked_up_at")
    private Instant pickedUpAt;
    @Column(name = "returned_at")
    private Instant returnedAt;
    @Column(name = "cancelled_at")
    private Instant cancelledAt;
    @Column(name = "cancellation_reason")
    private String cancellationReason;
}
