package com.explorenext.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VerifySubscriptionPaymentRequest {
    @NotBlank
    private String razorpayPaymentId;

    @NotBlank
    private String razorpaySubscriptionId;

    @NotBlank
    private String razorpaySignature;
}
