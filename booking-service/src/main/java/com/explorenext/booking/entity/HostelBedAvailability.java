package com.explorenext.booking.entity;

import com.explorenext.booking.enums.BedStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Per-bed, per-date occupancy state. A row marks a bed as RESERVED/OCCUPIED/
 * MAINTENANCE for a given night, guaranteeing a bed cannot be double-booked.
 */
@Entity
@Table(name = "hostel_availability",
        uniqueConstraints = @UniqueConstraint(name = "uq_hostel_avail_bed_date", columnNames = {"bed_id", "date"}),
        indexes = @Index(name = "idx_hostel_avail_bed_date", columnList = "bed_id,date"))
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelBedAvailability extends BaseEntity {
    @Column(name = "bed_id", nullable = false)
    private UUID bedId;
    @Column(nullable = false)
    private LocalDate date;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BedStatus status = BedStatus.RESERVED;
    /** Booking that holds this bed-night, when applicable. */
    private UUID bookingId;
}
