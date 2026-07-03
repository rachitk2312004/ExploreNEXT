package com.explorenext.booking.finance.entity;

import com.explorenext.booking.entity.BaseEntity;
import com.explorenext.booking.finance.enums.PayoutRequestStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "finance_payout_requests", indexes = {
        @Index(name = "idx_finance_payout_requests_partner", columnList = "partner_id,created_at"),
        @Index(name = "idx_finance_payout_requests_status", columnList = "status")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancePayoutRequest extends BaseEntity {
    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;

    @Column(name = "wallet_id", nullable = false)
    private UUID walletId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 8)
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayoutRequestStatus status = PayoutRequestStatus.PENDING;

    @Column(name = "bank_reference", length = 128)
    private String bankReference;

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "failure_reason", length = 512)
    private String failureReason;

    @Column(name = "auto_payout", nullable = false)
    private boolean autoPayout = false;
}
