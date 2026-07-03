package com.explorenext.booking.finance.dto.request;

import com.explorenext.booking.finance.enums.PaymentProviderType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class InitiatePaymentRequest {
    @NotNull
    private UUID orderId;
    @NotNull
    private PaymentProviderType provider;
    private String idempotencyKey;
    private String paymentMethod;
}
