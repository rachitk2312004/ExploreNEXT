package com.explorenext.booking.entity;

import com.explorenext.booking.enums.CarCategory;
import com.explorenext.booking.enums.CarFleetStatus;
import com.explorenext.booking.transport.enums.FuelType;
import com.explorenext.booking.transport.enums.TransmissionType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "cars", indexes = {
        @Index(name = "idx_cars_operator", columnList = "operator_id"),
        @Index(name = "idx_cars_category", columnList = "category")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Car extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private CarRentalOperator operator;

    @Column(nullable = false)
    private String name;
    private String brand;
    private String model;
    private Integer year;
    @Column(name = "registration_number")
    private String registrationNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CarCategory category = CarCategory.SEDAN;
    @Enumerated(EnumType.STRING)
    @Column(name = "fuel_type")
    private FuelType fuelType;
    @Enumerated(EnumType.STRING)
    private TransmissionType transmission;

    @Column(nullable = false)
    private int seats = 5;
    @Column(nullable = false)
    private int doors = 4;
    @Column(name = "luggage_capacity")
    private Integer luggageCapacity;
    @Column(name = "air_conditioning", nullable = false)
    private boolean airConditioning = true;
    @Column(nullable = false)
    private boolean gps = false;
    @Column(nullable = false)
    private boolean bluetooth = false;
    @Column(name = "child_seat", nullable = false)
    private boolean childSeat = false;
    private String color;

    @Column(name = "hourly_rate", precision = 14, scale = 2)
    private BigDecimal hourlyRate;
    @Column(name = "daily_rate", precision = 14, scale = 2)
    private BigDecimal dailyRate;
    @Column(name = "weekly_rate", precision = 14, scale = 2)
    private BigDecimal weeklyRate;
    @Column(name = "monthly_rate", precision = 14, scale = 2)
    private BigDecimal monthlyRate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CarFleetStatus status = CarFleetStatus.ACTIVE;
    @Column(nullable = false)
    private boolean visible = true;
    @Column(name = "maintenance_until")
    private Instant maintenanceUntil;
    private String coverImageUrl;
}
