package com.explorenext.booking.finance.entity;

import com.explorenext.booking.entity.BaseEntity;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "finance_webhook_events", indexes = {
        @Index(name = "idx_finance_webhook_unprocessed", columnList = "processed,created_at")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uq_finance_webhook_provider_event", columnNames = {"provider", "event_id"})
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinanceWebhookEvent extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentProviderType provider;

    @Column(name = "event_id", nullable = false, length = 255)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Column(length = 512)
    private String signature;

    @Column(nullable = false)
    private boolean verified = false;

    @Column(nullable = false)
    private boolean processed = false;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @Column(name = "error_message", length = 1024)
    private String errorMessage;
}
