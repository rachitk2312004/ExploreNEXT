package com.explorenext.booking.entity;

import com.explorenext.booking.enums.AccommodationUnitType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Generic blocked night for a bookable unit, used by the availability engine to
 * close a date (maintenance, owner block) independent of bookings.
 */
@Entity
@Table(name = "blocked_dates",
        uniqueConstraints = @UniqueConstraint(name = "uq_blocked_dates_unit_date", columnNames = {"unit_type", "unit_id", "date"}),
        indexes = @Index(name = "idx_blocked_dates_unit", columnList = "unit_type,unit_id,date"))
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BlockedDate extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "unit_type", nullable = false, length = 32)
    private AccommodationUnitType unitType;
    @Column(name = "unit_id", nullable = false)
    private UUID unitId;
    @Column(nullable = false)
    private LocalDate date;
    private String reason;
}
