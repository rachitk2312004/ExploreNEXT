package com.explorenext.booking.entity;

import com.explorenext.booking.enums.AccommodationUnitType;
import com.explorenext.booking.enums.PricingPeriodType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Date-ranged price override for a bookable unit (hotel room, house, hostel
 * dorm/private room). The pricing engine prefers the highest-priority matching
 * range (FESTIVAL > SEASONAL > WEEKEND) for a given night.
 */
@Entity
@Table(name = "seasonal_pricing",
        indexes = @Index(name = "idx_seasonal_pricing_unit", columnList = "unit_type,unit_id,start_date,end_date"))
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeasonalPricing extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "unit_type", nullable = false, length = 32)
    private AccommodationUnitType unitType;
    @Column(name = "unit_id", nullable = false)
    private UUID unitId;

    private String label;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PricingPeriodType periodType = PricingPeriodType.SEASONAL;
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal price;
}
