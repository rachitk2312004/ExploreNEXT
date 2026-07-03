package com.explorenext.booking.entity;

import com.explorenext.booking.enums.DriverVerificationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * A driver employed by a taxi operator. May be assigned to a default vehicle and is
 * matched to rides subject to availability + conflict checks at assignment time.
 */
@Entity
@Table(name = "drivers", indexes = {
        @Index(name = "idx_drivers_operator", columnList = "operator_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Driver extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private TaxiOperator operator;

    @Column(nullable = false)
    private String name;
    @Column(name = "license_number", nullable = false)
    private String licenseNumber;
    private String phone;
    /** Spoken languages (CSV). */
    @Column(columnDefinition = "TEXT")
    private String languages;
    @Column(name = "experience_years", nullable = false)
    private int experienceYears = 0;
    @Column(precision = 3, scale = 2)
    private BigDecimal rating;

    /** Default vehicle this driver operates; the assignment can still override per ride. */
    @Column(name = "assigned_vehicle_id")
    private UUID assignedVehicleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false)
    private DriverVerificationStatus verificationStatus = DriverVerificationStatus.PENDING;
    /** Whether the driver is currently available to take rides. */
    @Column(nullable = false)
    private boolean available = true;
    @Column(nullable = false)
    private boolean active = true;
    private String photoUrl;
}
