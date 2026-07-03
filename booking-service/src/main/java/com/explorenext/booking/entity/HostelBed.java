package com.explorenext.booking.entity;

import com.explorenext.booking.enums.BedStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "hostel_beds", indexes = {
        @Index(name = "idx_hostel_beds_dorm", columnList = "dorm_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelBed extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dorm_id", nullable = false)
    private HostelDorm dorm;

    /** Human label, e.g. "Bunk 3 (Top)". */
    @Column(nullable = false)
    private String label;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BedStatus status = BedStatus.AVAILABLE;
    /** Optional per-bed price override; falls back to the dorm's price-per-bed. */
    @Column(precision = 14, scale = 2)
    private BigDecimal price;
}
