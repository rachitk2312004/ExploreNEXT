package com.explorenext.auth.subscription;

import com.explorenext.auth.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RazorpaySubscriptionGatewaySignatureTest {

    private AppProperties appProperties;
    private RazorpaySubscriptionGateway gateway;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        AppProperties.RazorpayProperties rzp = appProperties.getRazorpay();
        rzp.setKeySecret("whsec_test_secret");
        rzp.setWebhookSecret("whsec_webhook");
        gateway = new RazorpaySubscriptionGateway(appProperties, new com.fasterxml.jackson.databind.ObjectMapper());
    }

    @Test
    void verifiesSubscriptionPaymentSignature() {
        String paymentId = "pay_123";
        String subId = "sub_456";
        String sig = hmac(paymentId + "|" + subId, "whsec_test_secret");
        assertTrue(gateway.verifySubscriptionPaymentSignature(paymentId, subId, sig));
    }

    @Test
    void rejectsInvalidSubscriptionPaymentSignature() {
        assertFalse(gateway.verifySubscriptionPaymentSignature("pay_1", "sub_1", "invalid"));
    }

    @Test
    void verifiesWebhookSignature() {
        String payload = "{\"event\":\"subscription.charged\"}";
        String sig = hmac(payload, "whsec_webhook");
        assertTrue(gateway.verifyWebhookSignature(payload, sig));
    }

    @Test
    void rejectsInvalidWebhookSignature() {
        assertFalse(gateway.verifyWebhookSignature("{}", "bad"));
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
