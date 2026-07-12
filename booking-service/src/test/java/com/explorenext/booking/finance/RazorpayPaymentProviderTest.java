package com.explorenext.booking.finance;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.finance.payment.RazorpayPaymentProvider;
import com.explorenext.booking.finance.spi.WebhookParseResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class RazorpayPaymentProviderTest {

    private static final String KEY_SECRET = "test_key_secret_1234567890";
    private static final String WEBHOOK_SECRET = "test_webhook_secret_abcdef";

    private RazorpayPaymentProvider provider;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getPayment().setProvider("RAZORPAY");
        props.getPayment().getRazorpay().setKeyId("rzp_test_key");
        props.getPayment().getRazorpay().setKeySecret(KEY_SECRET);
        props.getPayment().getRazorpay().setWebhookSecret(WEBHOOK_SECRET);
        provider = new RazorpayPaymentProvider(props, new ObjectMapper());
        // Do not call initClient — unit tests cover signature/parse without live API
    }

    @Test
    void providerType_isRazorpay() {
        assertEquals(com.explorenext.booking.finance.enums.PaymentProviderType.RAZORPAY, provider.providerType());
    }

    @Test
    void verifyPaymentSignature_acceptsValidHmac() {
        String orderId = "order_ABC123";
        String paymentId = "pay_XYZ789";
        String signature = hmac(orderId + "|" + paymentId, KEY_SECRET);
        assertTrue(provider.verifyPaymentSignature(orderId, paymentId, signature));
    }

    @Test
    void verifyPaymentSignature_rejectsInvalidHmac() {
        assertFalse(provider.verifyPaymentSignature("order_1", "pay_1", "deadbeef"));
        assertFalse(provider.verifyPaymentSignature("order_1", "pay_1", null));
        assertFalse(provider.verifyPaymentSignature(null, "pay_1", "sig"));
    }

    @Test
    void verifyWebhookSignature_acceptsValidHmac() {
        String payload = "{\"event\":\"payment.captured\",\"id\":\"evt_1\"}";
        String signature = hmac(payload, WEBHOOK_SECRET);
        assertTrue(provider.verifyWebhookSignature(payload, signature, WEBHOOK_SECRET));
    }

    @Test
    void verifyWebhookSignature_rejectsInvalidHmac() {
        String payload = "{\"event\":\"payment.captured\",\"id\":\"evt_1\"}";
        assertFalse(provider.verifyWebhookSignature(payload, "bad-signature", WEBHOOK_SECRET));
        assertFalse(provider.verifyWebhookSignature(payload, null, WEBHOOK_SECRET));
        assertFalse(provider.verifyWebhookSignature(payload, "sig", ""));
    }

    @Test
    void parseWebhook_paymentCaptured() {
        String payload = """
                {
                  "id": "evt_pay_captured_1",
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_ABC",
                        "order_id": "order_XYZ",
                        "status": "captured",
                        "amount": 250000,
                        "currency": "INR"
                      }
                    }
                  }
                }
                """;
        WebhookParseResult parsed = provider.parseWebhook(payload);
        assertEquals("evt_pay_captured_1", parsed.eventId());
        assertEquals("payment.captured", parsed.eventType());
        assertEquals("pay_ABC", parsed.providerPaymentId());
        assertEquals("order_XYZ", parsed.providerOrderId());
        assertEquals("CAPTURED", parsed.status());
        assertEquals(0, parsed.amount().compareTo(java.math.BigDecimal.valueOf(2500.00)));
        assertEquals("INR", parsed.currency());
    }

    @Test
    void parseWebhook_paymentFailed() {
        String payload = """
                {
                  "id": "evt_pay_failed_1",
                  "event": "payment.failed",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_FAIL",
                        "order_id": "order_FAIL",
                        "status": "failed",
                        "amount": 10000,
                        "currency": "INR"
                      }
                    }
                  }
                }
                """;
        WebhookParseResult parsed = provider.parseWebhook(payload);
        assertEquals("FAILED", parsed.status());
        assertEquals("payment.failed", parsed.eventType());
    }

    @Test
    void parseWebhook_refundProcessed() {
        String payload = """
                {
                  "id": "evt_refund_1",
                  "event": "refund.processed",
                  "payload": {
                    "refund": {
                      "entity": {
                        "id": "rfnd_1",
                        "payment_id": "pay_ABC",
                        "amount": 50000,
                        "currency": "INR",
                        "status": "processed"
                      }
                    }
                  }
                }
                """;
        WebhookParseResult parsed = provider.parseWebhook(payload);
        assertEquals("evt_refund_1", parsed.eventId());
        assertEquals("rfnd_1", parsed.providerRefundId());
        assertEquals("pay_ABC", parsed.providerPaymentId());
        assertEquals("REFUNDED", parsed.status());
    }

    @Test
    void parseWebhook_orderPaid() {
        String payload = """
                {
                  "id": "evt_order_paid",
                  "event": "order.paid",
                  "payload": {
                    "order": {
                      "entity": {
                        "id": "order_PAID",
                        "amount": 99900,
                        "currency": "INR",
                        "status": "paid"
                      }
                    },
                    "payment": {
                      "entity": {
                        "id": "pay_PAID",
                        "order_id": "order_PAID",
                        "amount": 99900,
                        "currency": "INR",
                        "status": "captured"
                      }
                    }
                  }
                }
                """;
        WebhookParseResult parsed = provider.parseWebhook(payload);
        assertEquals("CAPTURED", parsed.status());
        assertEquals("order_PAID", parsed.providerOrderId());
        assertEquals("pay_PAID", parsed.providerPaymentId());
    }

    @Test
    void sanitizeRefundIdempotencyKey_meetsRazorpayConstraints() {
        assertNull(RazorpayPaymentProvider.sanitizeRefundIdempotencyKey(null));
        assertNull(RazorpayPaymentProvider.sanitizeRefundIdempotencyKey("  "));
        String shortKey = RazorpayPaymentProvider.sanitizeRefundIdempotencyKey("abc");
        assertNotNull(shortKey);
        assertTrue(shortKey.length() >= 10);
        assertTrue(shortKey.matches("[A-Za-z0-9_-]+"));
        String stable = RazorpayPaymentProvider.sanitizeRefundIdempotencyKey(
                "cancel-refund-hotel-" + "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
        assertEquals(stable, RazorpayPaymentProvider.sanitizeRefundIdempotencyKey(stable));
        assertFalse(stable.contains("-reconcile"));
    }

    private static String hmac(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
