package com.explorenext.auth.controller;

import com.explorenext.auth.dto.request.VerifySubscriptionPaymentRequest;
import com.explorenext.auth.dto.response.ApiResponse;
import com.explorenext.auth.dto.response.SubscriptionCheckoutResponse;
import com.explorenext.auth.dto.response.SubscriptionDetailResponse;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.security.SecurityUtils;
import com.explorenext.auth.subscription.SubscriptionBillingService;
import com.explorenext.auth.subscription.SubscriptionWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Subscription billing")
public class SubscriptionBillingController {

    private final SubscriptionBillingService billingService;
    private final SubscriptionWebhookService webhookService;

    @GetMapping("/api/v1/users/subscription/detail")
    @Operation(summary = "Get detailed subscription status including billing period")
    public ResponseEntity<ApiResponse<SubscriptionDetailResponse>> detail() {
        SubscriptionDetailResponse detail = billingService.getDetail(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.success("Subscription detail", detail));
    }

    @PostMapping("/api/v1/users/subscription/checkout")
    @Operation(summary = "Create Razorpay subscription checkout session")
    public ResponseEntity<ApiResponse<SubscriptionCheckoutResponse>> checkout() {
        SubscriptionCheckoutResponse session = billingService.createCheckout(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.success("Checkout session created", session));
    }

    @PostMapping("/api/v1/users/subscription/verify")
    @Operation(summary = "Verify Razorpay subscription payment and activate Premium")
    public ResponseEntity<ApiResponse<UserResponse>> verify(@Valid @RequestBody VerifySubscriptionPaymentRequest request) {
        UserResponse user = billingService.verifyCheckoutPayment(SecurityUtils.getCurrentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Premium activated", user));
    }

    @PostMapping("/api/v1/users/subscription/cancel")
    @Operation(summary = "Cancel Premium at end of current billing period")
    public ResponseEntity<ApiResponse<UserResponse>> cancel() {
        UserResponse user = billingService.cancelSubscription(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.success("Cancellation scheduled", user));
    }

    @PostMapping("/api/v1/webhooks/razorpay/subscriptions")
    @Operation(summary = "Razorpay subscription webhook (signature verified, no JWT)")
    public ResponseEntity<Void> razorpayWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        var result = webhookService.handle(payload, signature);
        return switch (result) {
            case INVALID_SIGNATURE -> ResponseEntity.status(401).build();
            case MALFORMED_PAYLOAD -> ResponseEntity.badRequest().build();
            case ACCEPTED -> ResponseEntity.ok().build();
        };
    }
}
