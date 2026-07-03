package com.explorenext.booking.finance.entity;

import com.explorenext.booking.entity.BaseEntity;
import com.explorenext.booking.finance.enums.PromotionType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "finance_promotions", uniqueConstraints = {
        @UniqueConstraint(name = "uq_finance_promotions_code", columnNames = "code")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancePromotion extends BaseEntity {
    @Column(nullable = false, length = 64, unique = true)
    private String code;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "promotion_type", nullable = false, length = 30)
    private PromotionType promotionType = PromotionType.DISCOUNT;

    @Column(name = "percent_off", precision = 5, scale = 2)
    private BigDecimal percentOff;

    @Column(name = "flat_off", precision = 14, scale = 2)
    private BigDecimal flatOff;

    @Column(name = "max_discount", precision = 14, scale = 2)
    private BigDecimal maxDiscount;

    @Column(name = "min_subtotal", precision = 14, scale = 2)
    private BigDecimal minSubtotal;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    @Column(nullable = false)
    private boolean featured = false;

    @Column(nullable = false)
    private boolean seasonal = false;

    @Column(length = 20)
    private String vertical;

    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "usage_count", nullable = false)
    private int usageCount = 0;

    @Column(nullable = false)
    private boolean active = true;
}
