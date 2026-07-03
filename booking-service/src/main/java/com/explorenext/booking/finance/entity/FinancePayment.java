package com.explorenext.booking.finance.entity;

import com.explorenext.booking.entity.BaseEntity;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "finance_payments", indexes = {
        @Index(name = "idx_finance_payments_order", columnList = "order_id"),
        @Index(name = "idx_finance_payments_user", columnList = "user_id,created_at"),
        @Index(name = "idx_finance_payments_status", columnList = "status"),
        @Index(name = "idx_finance_payments_provider", columnList = "provider,provider_payment_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancePayment extends BaseEntity {
    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentProviderType provider = PaymentProviderType.MOCK;

    @Column(name = "provider_payment_id")
    private String providerPaymentId;

    @Column(name = "provider_order_id")
    private String providerOrderId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 8)
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FinancePaymentStatus status = FinancePaymentStatus.PENDING;

    @Column(name = "payment_method", length = 30)
    private String paymentMethod;

    @Column(name = "idempotency_key", unique = true, length = 128)
    private String idempotencyKey;

    @Column(name = "authorized_at")
    private Instant authorizedAt;

    @Column(name = "captured_at")
    private Instant capturedAt;

    @Column(name = "failed_at")
    private Instant failedAt;

    @Column(name = "failure_reason", length = 512)
    private String failureReason;

    @Column(name = "refunded_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Column(name = "metadata_json", columnDefinition = "TEXT")
    private String metadataJson;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;
}
