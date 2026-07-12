package com.explorenext.auth.entity;

import com.explorenext.auth.enums.SubscriptionStatus;
import com.explorenext.auth.enums.SubscriptionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "subscriptions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subscription extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionType type = SubscriptionType.FREE;

    @Column(nullable = false)
    private boolean active = true;

    private Instant startDate;

    private Instant expiryDate;

    private String paymentProvider;

    private String externalSubscriptionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private SubscriptionStatus status = SubscriptionStatus.FREE;

    private String razorpayPlanId;

    private Instant currentPeriodStart;

    private Instant currentPeriodEnd;

    @Column(nullable = false)
    @Builder.Default
    private boolean cancelAtPeriodEnd = false;

    private String lastRazorpayPaymentId;

    /** Razorpay subscription id while checkout is in progress (not yet verified). */
    private String pendingCheckoutSubscriptionId;

    /** Last known Razorpay provider status (e.g. active, halted). */
    private String providerStatus;

    /**
     * End of the billing period last applied from Razorpay — used to reject stale/out-of-order webhooks.
     */
    private Instant lastSyncedPeriodEnd;
}
