package com.explorenext.auth.dto.response;

import com.explorenext.auth.enums.SubscriptionStatus;
import com.explorenext.auth.enums.SubscriptionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionDetailResponse {
    private SubscriptionType planType;
    private SubscriptionStatus status;
    private boolean entitled;
    private boolean active;
    private String paymentProvider;
    private String razorpaySubscriptionId;
    private String planName;
    private Long priceAmountPaise;
    private String currency;
    private Instant currentPeriodStart;
    private Instant currentPeriodEnd;
    private boolean cancelAtPeriodEnd;
    private Instant startDate;
    private Instant expiryDate;
}
