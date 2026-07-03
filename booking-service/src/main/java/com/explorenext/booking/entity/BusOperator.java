package com.explorenext.booking.entity;

import com.explorenext.booking.enums.PropertyStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "bus_operators", indexes = {
        @Index(name = "idx_bus_operators_partner", columnList = "partner_id"),
        @Index(name = "idx_bus_operators_region_status", columnList = "base_region,status")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusOperator extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;

    @Column(nullable = false)
    private String name;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(columnDefinition = "TEXT")
    private String operatingRegions;
    @Column(name = "base_region", nullable = false)
    private String baseRegion;
    @Column(nullable = false)
    private String country = "India";

    private String contactNumber;
    private String contactEmail;
    private String gstNumber;
    private String licenseNumber;
    private String insuranceNumber;

    @Column(nullable = false, length = 8)
    private String currency = "INR";
    @Column(name = "base_fare", nullable = false, precision = 14, scale = 2)
    private BigDecimal baseFare = BigDecimal.ZERO;
    @Column(name = "per_km_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal perKmRate = BigDecimal.ZERO;
    @Column(name = "weekend_surcharge_percent", nullable = false, precision = 6, scale = 2)
    private BigDecimal weekendSurchargePercent = BigDecimal.ZERO;
    @Column(name = "seasonal_multiplier", nullable = false, precision = 5, scale = 2)
    private BigDecimal seasonalMultiplier = BigDecimal.ONE;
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
