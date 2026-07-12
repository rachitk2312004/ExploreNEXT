package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Checkout payload returned with every booking that requires payment. */
@Data
@Builder
public class PaymentCheckoutDetails {
    private UUID financeOrderId;
    private String orderNumber;
    private UUID paymentId;
    private PaymentProviderType provider;
    private FinancePaymentStatus paymentStatus;
    private PlatformEntityType entityType;
    private UUID bookingId;
    private BigDecimal amount;
    private String currency;
    private String checkoutKey;
    private String providerOrderId;
    private Long amountMinor;
    private String receipt;
    private Instant holdExpiresAt;
}
