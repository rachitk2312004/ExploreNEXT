package com.explorenext.booking.finance.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class InitiatePaymentRequest {
    @NotNull
    private UUID orderId;
    /**
     * Ignored if present. Provider is selected server-side from {@code app.payment.provider}.
     * Retained only so older clients sending the field do not fail JSON binding.
     */
    @Deprecated
    private String provider;
    private String idempotencyKey;
    private String paymentMethod;
}
