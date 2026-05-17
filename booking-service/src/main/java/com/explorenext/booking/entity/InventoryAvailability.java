package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "inventory_availability")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryAvailability extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;
    @Column(nullable = false)
    private Instant slotStart;
    @Column(nullable = false)
    private Instant slotEnd;
    @Column(nullable = false)
    private int totalUnits = 1;
    @Column(nullable = false)
    private int bookedUnits = 0;
    @Column(precision = 14, scale = 2)
    private BigDecimal priceOverride;
    @Column(nullable = false)
    private boolean blocked = false;
}
