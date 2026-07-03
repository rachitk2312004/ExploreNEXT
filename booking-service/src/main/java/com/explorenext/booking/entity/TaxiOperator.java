package com.explorenext.booking.entity;

import com.explorenext.booking.enums.PropertyStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * A taxi operator's business profile, owned by a {@link Partner}. Holds operator-level
 * fare surcharges (night, airport, waiting, surge, minimum fare); per-km / per-minute /
 * base rates live on each {@link Vehicle} so categories can be priced independently.
 * Reuses the shared moderation, documents, featured-listing, review, and refund modules.
 */
@Entity
@Table(name = "taxi_operators", indexes = {
        @Index(name = "idx_taxi_operators_partner", columnList = "partner_id"),
        @Index(name = "idx_taxi_operators_city_status", columnList = "base_city,status")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxiOperator extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;

    @Column(nullable = false)
    private String name;
    @Column(columnDefinition = "TEXT")
    private String description;

    /** Cities the operator serves (CSV of city names). */
    @Column(columnDefinition = "TEXT")
    private String operatingCities;
    @Column(name = "base_city", nullable = false)
    private String baseCity;
    @Column(nullable = false)
    private String country = "India";
    /** Free-form operating hours, e.g. "24x7" or "06:00–23:00". */
    private String operatingHours;

    private String contactNumber;
    private String contactEmail;
    private String gstNumber;
    private String licenseNumber;
    private String insuranceNumber;
    private Double latitude;
    private Double longitude;

    // ── Operator-level fare configuration ──
    @Column(nullable = false, length = 8)
    private String currency = "INR";
    @Column(name = "night_surcharge_percent", nullable = false, precision = 6, scale = 2)
    private BigDecimal nightSurchargePercent = BigDecimal.ZERO;
    /** Local hour (0-23) at/after which the night surcharge applies. */
    @Column(name = "night_start_hour", nullable = false)
    private int nightStartHour = 22;
    /** Local hour (0-23) before which the night surcharge applies. */
    @Column(name = "night_end_hour", nullable = false)
    private int nightEndHour = 5;
    @Column(precision = 14, scale = 2)
    private BigDecimal airportSurcharge = BigDecimal.ZERO;
    @Column(name = "waiting_charge_per_minute", precision = 14, scale = 2)
    private BigDecimal waitingChargePerMinute = BigDecimal.ZERO;
    @Column(name = "surge_multiplier", nullable = false, precision = 5, scale = 2)
    private BigDecimal surgeMultiplier = BigDecimal.ONE;
    @Column(name = "minimum_fare", precision = 14, scale = 2)
    private BigDecimal minimumFare = BigDecimal.ZERO;
    /** When true, ride requests auto-accept (still need assignment). */
    @Column(name = "instant_book", nullable = false)
    private boolean instantBook = false;

    private String coverImageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PropertyStatus status = PropertyStatus.DRAFT;
    @Column(nullable = false)
    private boolean featured = false;
    @Column(columnDefinition = "TEXT")
    private String moderationNote;
}
