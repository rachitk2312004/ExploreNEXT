package com.explorenext.booking.finance.payment;

import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.spi.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * In-process gateway used for local/dev flows. Authorizes and captures immediately.
 */
@Component
@RequiredArgsConstructor
public class MockPaymentProvider implements PaymentProvider {
    static final String MOCK_SIGNATURE = "mock-sig";

    private final ObjectMapper objectMapper;

    @Override
    public PaymentProviderType providerType() {
        return PaymentProviderType.MOCK;
    }

    @Override
    public PaymentIntentResult createPaymentIntent(PaymentIntentRequest request) {
        String paymentId = "mock_pay_" + UUID.randomUUID();
        return new PaymentIntentResult(
                paymentId,
                "mock_order_" + request.orderId(),
                "mock_secret_" + paymentId,
                "CAPTURED"
        );
    }

    @Override
    public PaymentCaptureResult capturePayment(String providerPaymentId, BigDecimal amount) {
        return new PaymentCaptureResult("CAPTURED", amount);
    }

    @Override
    public RefundResult refundPayment(String providerPaymentId, BigDecimal amount, String reason) {
        return new RefundResult("mock_refund_" + UUID.randomUUID(), "REFUNDED", amount);
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signature, String secret) {
        return MOCK_SIGNATURE.equals(signature);
    }

    @Override
    public WebhookParseResult parseWebhook(String payload) {
        try {
            JsonNode node = objectMapper.readTree(payload);
            return new WebhookParseResult(
                    text(node, "eventId"),
                    text(node, "eventType"),
                    text(node, "providerPaymentId"),
                    text(node, "status"),
                    decimal(node, "amount")
            );
        } catch (Exception ignored) {
            return new WebhookParseResult(null, "unknown", null, "UNKNOWN", null);
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static BigDecimal decimal(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        return value.decimalValue();
    }
}
