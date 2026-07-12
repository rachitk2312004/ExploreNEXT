package com.explorenext.auth.entity;

import com.explorenext.auth.enums.WebhookProcessingState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "subscription_webhook_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionWebhookEvent extends BaseEntity {

    @Column(name = "event_id", nullable = false, unique = true, length = 128)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 128)
    private String eventType;

    @Column(name = "razorpay_subscription_id", length = 64)
    private String razorpaySubscriptionId;

    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "signature_verified", nullable = false)
    private boolean signatureVerified;

    /** @deprecated use {@link #processingState} */
    @Deprecated
    @Column(nullable = false)
    @Builder.Default
    private boolean processed = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_state", nullable = false)
    @Builder.Default
    private WebhookProcessingState processingState = WebhookProcessingState.RECEIVED;

    @Column(name = "processing_error", length = 512)
    private String processingError;
}
