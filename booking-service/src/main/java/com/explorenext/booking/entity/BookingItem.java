package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "booking_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingItem extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;
    @Column(nullable = false)
    private int quantity = 1;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotal;
    private Instant slotStart;
    private Instant slotEnd;
}
