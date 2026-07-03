package com.explorenext.booking.finance.entity;

import com.explorenext.booking.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "finance_order_items", indexes = {
        @Index(name = "idx_finance_order_items_order", columnList = "order_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinanceOrderItem extends BaseEntity {
    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(nullable = false, length = 255)
    private String label;

    @Column(nullable = false)
    private int quantity = 1;

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount = BigDecimal.ZERO;

    @Column(name = "item_type", nullable = false, length = 30)
    private String itemType = "LINE_ITEM";
}
