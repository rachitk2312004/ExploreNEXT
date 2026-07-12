package com.explorenext.booking.finance.controller;

import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.webhooks.WebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/finance/webhooks")
@RequiredArgsConstructor
@Tag(name = "Finance Webhooks", description = "Payment provider webhooks. Signatures are verified per-provider (Razorpay HMAC, mock-sig for MOCK).")
public class PaymentWebhookController {

    private final WebhookService webhookService;

    @PostMapping("/razorpay")
    @Operation(summary = "Razorpay payment webhook")
    public ResponseEntity<Void> razorpay(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        webhookService.handleWebhook(PaymentProviderType.RAZORPAY, payload, signature);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/stripe")
    @Operation(summary = "Stripe payment webhook")
    public ResponseEntity<Void> stripe(
            @RequestBody String payload,
            @RequestHeader(value = "Stripe-Signature", required = false) String signature) {
        webhookService.handleWebhook(PaymentProviderType.STRIPE, payload, signature);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/paypal")
    @Operation(summary = "PayPal payment webhook")
    public ResponseEntity<Void> paypal(
            @RequestBody String payload,
            @RequestHeader(value = "PAYPAL-TRANSMISSION-SIG", required = false) String signature) {
        webhookService.handleWebhook(PaymentProviderType.PAYPAL, payload, signature);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/mock")
    @Operation(summary = "Mock payment webhook (development)")
    public ResponseEntity<Void> mock(
            @RequestBody String payload,
            @RequestHeader(value = "X-Mock-Signature", required = false) String signature) {
        webhookService.handleWebhook(PaymentProviderType.MOCK, payload, signature);
        return ResponseEntity.ok().build();
    }
}
