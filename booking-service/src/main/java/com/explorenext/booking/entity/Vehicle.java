package com.explorenext.booking.entity;

import com.explorenext.booking.enums.VehicleCategory;
import com.explorenext.booking.enums.VehicleStatus;
import com.explorenext.booking.transport.enums.FuelType;
import com.explorenext.booking.transport.enums.TransmissionType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * A vehicle in a taxi operator's fleet. Holds the per-category fare rates so a Mini and a
 * Luxury can be priced differently while sharing the operator's surcharge policy.
 */
@Entity
@Table(name = "vehicles", indexes = {
        @Index(name = "idx_vehicles_operator", columnList = "operator_id"),
        @Index(name = "idx_vehicles_category", columnList = "category")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Vehicle extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private TaxiOperator operator;

    @Column(nullable = false)
    private String name;
    @Column(name = "registration_number", nullable = false)
    private String registrationNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VehicleCategory category = VehicleCategory.SEDAN;
    @Enumerated(EnumType.STRING)
    @Column(name = "fuel_type")
    private FuelType fuelType;
    @Enumerated(EnumType.STRING)
    private TransmissionType transmission;

    @Column(nullable = false)
    private int seats = 4;
    @Column(name = "luggage_capacity", nullable = false)
    private int luggageCapacity = 1;
    @Column(name = "air_conditioning", nullable = false)
    private boolean airConditioning = true;
    private String color;

    // ── Per-vehicle fare rates ──
    @Column(name = "base_fare", nullable = false, precision = 14, scale = 2)
    private BigDecimal baseFare = BigDecimal.ZERO;
    @Column(name = "per_km_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal perKmRate = BigDecimal.ZERO;
    @Column(name = "per_minute_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal perMinuteRate = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VehicleStatus status = VehicleStatus.ACTIVE;
    /** Whether the vehicle is shown/bookable by guests. */
    @Column(nullable = false)
    private boolean visible = true;
    private String coverImageUrl;
}
