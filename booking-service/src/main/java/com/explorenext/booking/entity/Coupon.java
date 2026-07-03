package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Discount coupon applied by the pricing engine. A coupon is either a percentage
 * (with an optional cap) or a flat amount off the room subtotal.
 */
@Entity
@Table(name = "coupons",
        uniqueConstraints = @UniqueConstraint(name = "uq_coupons_code", columnNames = "code"))
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Coupon extends BaseEntity {
    @Column(nullable = false, length = 64)
    private String code;
    private String description;
    /** Percent off (0-100); null when this is a flat-amount coupon. */
    @Column(precision = 5, scale = 2)
    private BigDecimal percentOff;
    /** Flat amount off; null when this is a percentage coupon. */
    @Column(precision = 14, scale = 2)
    private BigDecimal flatOff;
    /** Maximum discount when percentage based. */
    @Column(precision = 14, scale = 2)
    private BigDecimal maxDiscount;
    /** Minimum room subtotal required to apply. */
    @Column(precision = 14, scale = 2)
    private BigDecimal minSubtotal;
    private LocalDate validFrom;
    private LocalDate validUntil;
    @Column(nullable = false)
    private boolean active = true;
}
