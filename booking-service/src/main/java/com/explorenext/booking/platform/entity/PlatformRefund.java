package com.explorenext.booking.platform.entity;

import com.explorenext.booking.entity.BaseEntity;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.enums.RefundType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A refund request against a booking from any booking-capable vertical. The
 * refundable amount is computed by the vertical's {@code RefundSourceResolver}
 * from the booking's cancellation policy. Named distinctly from the legacy
 * payment-level {@code Refund} entity.
 */
@Entity
@Table(name = "platform_refunds", indexes = {
        @Index(name = "idx_platform_refunds_user", columnList = "user_id,created_at"),
        @Index(name = "idx_platform_refunds_status", columnList = "status,created_at"),
        @Index(name = "idx_platform_refunds_booking", columnList = "entity_type,booking_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlatformRefund extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 16)
    private PlatformEntityType entityType;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "partner_id")
    private UUID partnerId;

    @Column(nullable = false, length = 8)
    private String currency = "INR";

    @Column(name = "paid_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "requested_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal requestedAmount = BigDecimal.ZERO;

    @Column(name = "approved_amount", precision = 14, scale = 2)
    private BigDecimal approvedAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RefundType type = RefundType.FULL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RefundStatus status = RefundStatus.REQUESTED;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(name = "policy_note", columnDefinition = "TEXT")
    private String policyNote;

    @Column(name = "admin_note", columnDefinition = "TEXT")
    private String adminNote;

    @Column(name = "requested_by")
    private UUID requestedBy;

    @Column(name = "processed_by")
    private UUID processedBy;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "finance_payment_id")
    private UUID financePaymentId;

    @Column(name = "provider_refund_id", length = 255)
    private String providerRefundId;

    @Column(name = "disbursed_at")
    private Instant disbursedAt;

    /** Stable server key: {@code cancel-refund-{entityType}-{bookingId}}. */
    @Column(name = "idempotency_key", length = 128)
    private String idempotencyKey;

    @Column(name = "failure_reason", length = 512)
    private String failureReason;

    @Column(name = "provider_status", length = 32)
    private String providerStatus;

    @Column(name = "ledger_applied", nullable = false)
    @Builder.Default
    private boolean ledgerApplied = false;

    @Column(name = "policy_snapshot_json", columnDefinition = "TEXT")
    private String policySnapshotJson;

    @Column(name = "auto_disbursed", nullable = false)
    @Builder.Default
    private boolean autoDisbursed = false;

    /** GUEST / PARTNER / ADMIN / SYSTEM */
    @Column(name = "cancellation_actor", length = 16)
    private String cancellationActor;

    /** GUEST_CANCELLATION / PARTNER_COMPENSATION / TRIP_CANCELLATION / NOT_APPLICABLE */
    @Column(name = "policy_type", length = 32)
    private String policyType;
}
