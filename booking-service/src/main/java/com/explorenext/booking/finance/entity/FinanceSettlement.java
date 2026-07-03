package com.explorenext.booking.finance.entity;

import com.explorenext.booking.entity.BaseEntity;
import com.explorenext.booking.finance.enums.SettlementStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "finance_settlements", indexes = {
        @Index(name = "idx_finance_settlements_partner", columnList = "partner_id,created_at"),
        @Index(name = "idx_finance_settlements_status", columnList = "status"),
        @Index(name = "idx_finance_settlements_order", columnList = "order_id")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uq_finance_settlements_settlement_number", columnNames = "settlement_number")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinanceSettlement extends BaseEntity {
    @Column(name = "settlement_number", nullable = false, length = 32, unique = true)
    private String settlementNumber;

    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "payment_id")
    private UUID paymentId;

    @Column(nullable = false, length = 8)
    private String currency = "INR";

    @Column(name = "gross_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal grossAmount = BigDecimal.ZERO;

    @Column(name = "platform_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal platformFee = BigDecimal.ZERO;

    @Column(name = "commission_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal commissionAmount = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "partner_earnings", nullable = false, precision = 14, scale = 2)
    private BigDecimal partnerEarnings = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SettlementStatus status = SettlementStatus.PENDING;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "hold_reason", length = 512)
    private String holdReason;
}
