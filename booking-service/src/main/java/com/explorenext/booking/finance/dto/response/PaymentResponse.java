package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class PaymentResponse {
    private UUID id;
    private UUID orderId;
    private UUID userId;
    private PaymentProviderType provider;
    private String providerPaymentId;
    private String providerOrderId;
    private BigDecimal amount;
    private String currency;
    private FinancePaymentStatus status;
    private String paymentMethod;
    private BigDecimal refundedAmount;
    private Instant authorizedAt;
    private Instant capturedAt;
    private Instant failedAt;
    private String failureReason;
    private Instant createdAt;

    /** Public Razorpay key id for Checkout (never the secret). */
    private String checkoutKey;
    /** Provider receipt / reference shown in Checkout. */
    private String receipt;
    /** Amount in minor units (paise) for Razorpay Checkout. */
    private Long amountMinor;
}
