package com.explorenext.booking.finance.payment;

import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.spi.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Shared stub behaviour for external gateways until real SDK integrations land.
 */
@RequiredArgsConstructor
abstract class AbstractStubPaymentProvider implements PaymentProvider {
    private final ObjectMapper objectMapper;

    protected abstract String idPrefix();

    @Override
    public PaymentIntentResult createPaymentIntent(PaymentIntentRequest request) {
        String paymentId = idPrefix() + UUID.randomUUID();
        return new PaymentIntentResult(
                paymentId,
                idPrefix() + "order_" + request.orderId(),
                idPrefix() + "secret_" + paymentId,
                "AUTHORIZED"
        );
    }

    @Override
    public PaymentCaptureResult capturePayment(String providerPaymentId, BigDecimal amount) {
        return new PaymentCaptureResult("CAPTURED", amount);
    }

    @Override
    public RefundResult refundPayment(String providerPaymentId, BigDecimal amount, String reason) {
        return new RefundResult(idPrefix() + "refund_" + UUID.randomUUID(), "REFUNDED", amount);
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signature, String secret) {
        return false;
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
            return new WebhookParseResult(null, providerType().name().toLowerCase() + ".unknown", null, "UNKNOWN", null);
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
