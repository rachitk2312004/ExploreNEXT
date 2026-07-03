package com.explorenext.booking.finance.entity;

import com.explorenext.booking.entity.BaseEntity;
import com.explorenext.booking.finance.enums.FinanceOrderStatus;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "finance_orders", indexes = {
        @Index(name = "idx_finance_orders_user", columnList = "user_id,created_at"),
        @Index(name = "idx_finance_orders_partner", columnList = "partner_id,created_at"),
        @Index(name = "idx_finance_orders_status", columnList = "status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uq_finance_orders_booking", columnNames = {"entity_type", "booking_id"}),
        @UniqueConstraint(name = "uq_finance_orders_order_number", columnNames = "order_number")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinanceOrder extends BaseEntity {
    @Column(name = "order_number", nullable = false, length = 32, unique = true)
    private String orderNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 20)
    private PlatformEntityType entityType;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;

    @Column(nullable = false, length = 8)
    private String currency = "INR";

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "coupon_code", length = 64)
    private String couponCode;

    @Column(name = "coupon_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal couponAmount = BigDecimal.ZERO;

    @Column(name = "platform_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal platformFee = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "gst_percent", nullable = false, precision = 6, scale = 2)
    private BigDecimal gstPercent = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FinanceOrderStatus status = FinanceOrderStatus.PENDING;

    @Column(length = 512)
    private String description;
}
