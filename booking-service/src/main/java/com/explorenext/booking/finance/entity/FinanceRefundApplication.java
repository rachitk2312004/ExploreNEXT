package com.explorenext.booking.finance.entity;

import com.explorenext.booking.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Idempotent ledger of provider refund applications (API or webhook).
 */
@Entity
@Table(name = "finance_refund_applications", indexes = {
        @Index(name = "idx_finance_refund_applications_payment", columnList = "finance_payment_id")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uq_finance_refund_applications_provider", columnNames = "provider_refund_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinanceRefundApplication extends BaseEntity {
    @Column(name = "finance_payment_id", nullable = false)
    private UUID financePaymentId;

    @Column(name = "provider_refund_id", nullable = false, length = 255)
    private String providerRefundId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 32)
    private String source;

    @Column(name = "platform_refund_id")
    private UUID platformRefundId;
}
