package com.explorenext.booking.entity;

import com.explorenext.booking.enums.FuelPolicy;
import com.explorenext.booking.enums.PropertyStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "car_rental_operators", indexes = {
        @Index(name = "idx_car_operators_partner", columnList = "partner_id"),
        @Index(name = "idx_car_operators_city_status", columnList = "base_city,status")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CarRentalOperator extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;

    @Column(nullable = false)
    private String name;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(name = "operating_cities", columnDefinition = "TEXT")
    private String operatingCities;
    @Column(name = "base_city", nullable = false)
    private String baseCity;
    @Column(nullable = false)
    private String country = "India";
    private String businessHours;
    private String contactNumber;
    private String contactEmail;
    private String gstNumber;
    private String licenseNumber;
    private String insuranceNumber;

    @Column(nullable = false, length = 8)
    private String currency = "INR";
    @Column(name = "hourly_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal hourlyRate = BigDecimal.ZERO;
    @Column(name = "daily_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal dailyRate = BigDecimal.ZERO;
    @Column(name = "weekly_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal weeklyRate = BigDecimal.ZERO;
    @Column(name = "monthly_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal monthlyRate = BigDecimal.ZERO;
    @Column(name = "weekend_surcharge_percent", nullable = false, precision = 6, scale = 2)
    private BigDecimal weekendSurchargePercent = BigDecimal.ZERO;
    @Column(name = "seasonal_multiplier", nullable = false, precision = 5, scale = 2)
    private BigDecimal seasonalMultiplier = BigDecimal.ONE;
    @Column(name = "airport_pickup_surcharge", nullable = false, precision = 14, scale = 2)
    private BigDecimal airportPickupSurcharge = BigDecimal.ZERO;
    @Column(name = "airport_return_surcharge", nullable = false, precision = 14, scale = 2)
    private BigDecimal airportReturnSurcharge = BigDecimal.ZERO;
    @Column(name = "insurance_fee_flat", nullable = false, precision = 14, scale = 2)
    private BigDecimal insuranceFeeFlat = BigDecimal.ZERO;
    @Column(name = "deposit_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal depositAmount = BigDecimal.ZERO;
    @Column(name = "deposit_percent", nullable = false, precision = 6, scale = 2)
    private BigDecimal depositPercent = BigDecimal.ZERO;
    @Column(name = "late_fee_per_hour", nullable = false, precision = 14, scale = 2)
    private BigDecimal lateFeePerHour = BigDecimal.ZERO;
    @Column(name = "damage_fee_flat", nullable = false, precision = 14, scale = 2)
    private BigDecimal damageFeeFlat = BigDecimal.ZERO;
    @Enumerated(EnumType.STRING)
    @Column(name = "fuel_policy", nullable = false)
    private FuelPolicy fuelPolicy = FuelPolicy.FULL_TO_FULL;
    @Column(name = "included_km_per_day", nullable = false)
    private int includedKmPerDay = 200;
    @Column(name = "extra_km_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal extraKmRate = BigDecimal.ZERO;
    @Column(name = "platform_fee_percent", nullable = false, precision = 6, scale = 2)
    private BigDecimal platformFeePercent = new BigDecimal("5");
    @Column(name = "gst_percent", nullable = false, precision = 6, scale = 2)
    private BigDecimal gstPercent = new BigDecimal("5");

    private String coverImageUrl;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PropertyStatus status = PropertyStatus.DRAFT;
    @Column(nullable = false)
    private boolean featured = false;
    @Column(columnDefinition = "TEXT")
    private String moderationNote;
}
