package com.explorenext.booking.finance.payment;

import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.spi.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * In-process gateway used for local/dev/test flows. Authorizes and captures immediately.
 * Not registered under the {@code prod} profile.
 */
@Component
@Profile("!prod")
@RequiredArgsConstructor
public class MockPaymentProvider implements PaymentProvider {
    static final String MOCK_SIGNATURE = "mock-sig";

    private final ObjectMapper objectMapper;
    private final ConcurrentMap<String, RefundResult> issuedByKey = new ConcurrentHashMap<>();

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
        return refundPayment(providerPaymentId, amount, reason, null);
    }

    @Override
    public RefundResult refundPayment(String providerPaymentId, BigDecimal amount, String reason,
                                      String idempotencyKey) {
        String key = idempotencyKey != null && !idempotencyKey.isBlank() ? idempotencyKey : null;
        if (key != null) {
            RefundResult existing = issuedByKey.get(key);
            if (existing != null) {
                return existing;
            }
        }
        String refundId = key != null
                ? "mock_refund_" + UUID.nameUUIDFromBytes(key.getBytes())
                : "mock_refund_" + UUID.randomUUID();
        RefundResult result = new RefundResult(refundId, "REFUNDED", amount);
        if (key != null) {
            RefundResult raced = issuedByKey.putIfAbsent(key, result);
            return raced != null ? raced : result;
        }
        return result;
    }

    @Override
    public java.util.Optional<RefundResult> findRefundByIdempotencyKey(String providerPaymentId,
                                                                       String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.ofNullable(issuedByKey.get(idempotencyKey));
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
