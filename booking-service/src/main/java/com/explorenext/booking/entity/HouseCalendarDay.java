package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Per-house, per-date calendar entry. A row exists only when the date is booked
 * or blocked (owner block / cleaning / maintenance); absence of a row means the
 * date is open at the house's nightly rate. The unique (house_id, date)
 * constraint guarantees a date can never be double-booked.
 */
@Entity
@Table(name = "house_calendar",
        uniqueConstraints = @UniqueConstraint(name = "uq_house_calendar_house_date", columnNames = {"house_id", "date"}),
        indexes = @Index(name = "idx_house_calendar_house_date", columnList = "house_id,date"))
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HouseCalendarDay extends BaseEntity {
    @Column(name = "house_id", nullable = false)
    private UUID houseId;
    @Column(nullable = false)
    private LocalDate date;
    /** Held by a guest booking. */
    @Column(nullable = false)
    private boolean booked = false;
    /** Owner block (unavailable, not for sale). */
    @Column(nullable = false)
    private boolean blocked = false;
    /** Cleaning/turnover day. */
    @Column(nullable = false)
    private boolean cleaningDay = false;
    /** Maintenance block. */
    @Column(nullable = false)
    private boolean maintenance = false;
    @Column(length = 255)
    private String blockReason;
    @Column(precision = 14, scale = 2)
    private BigDecimal priceOverride;
    private UUID bookingId;
}
