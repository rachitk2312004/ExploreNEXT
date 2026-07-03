package com.explorenext.booking.entity;

import com.explorenext.booking.enums.BikeCategory;
import com.explorenext.booking.enums.BikeFleetStatus;
import com.explorenext.booking.transport.enums.FuelType;
import com.explorenext.booking.transport.enums.TransmissionType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bikes", indexes = {
        @Index(name = "idx_bikes_operator", columnList = "operator_id"),
        @Index(name = "idx_bikes_category", columnList = "category")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bike extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private BikeRentalOperator operator;

    @Column(nullable = false)
    private String name;
    private String brand;
    private String model;
    private Integer year;
    @Column(name = "registration_number")
    private String registrationNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BikeCategory category = BikeCategory.COMMUTER;
    @Column(name = "engine_cc")
    private Integer engineCc;
    @Enumerated(EnumType.STRING)
    @Column(name = "fuel_type")
    private FuelType fuelType;
    @Enumerated(EnumType.STRING)
    private TransmissionType transmission;

    @Column(name = "helmet_included", nullable = false)
    private boolean helmetIncluded = true;
    @Column(name = "top_box", nullable = false)
    private boolean topBox = false;
    @Column(name = "mobile_holder", nullable = false)
    private boolean mobileHolder = false;
    @Column(nullable = false)
    private boolean abs = false;
    private BigDecimal mileage;
    private String color;

    @Column(name = "hourly_rate", precision = 14, scale = 2)
    private BigDecimal hourlyRate;
    @Column(name = "half_day_rate", precision = 14, scale = 2)
    private BigDecimal halfDayRate;
    @Column(name = "full_day_rate", precision = 14, scale = 2)
    private BigDecimal fullDayRate;
    @Column(name = "weekly_rate", precision = 14, scale = 2)
    private BigDecimal weeklyRate;
    @Column(name = "monthly_rate", precision = 14, scale = 2)
    private BigDecimal monthlyRate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BikeFleetStatus status = BikeFleetStatus.ACTIVE;
    @Column(nullable = false)
    private boolean visible = true;
    @Column(name = "maintenance_until")
    private Instant maintenanceUntil;
    private String coverImageUrl;
}
