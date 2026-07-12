package com.explorenext.booking.finance;

import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.payment.MockPaymentProvider;
import com.explorenext.booking.finance.spi.PaymentIntentRequest;
import com.explorenext.booking.finance.spi.PaymentIntentResult;
import com.explorenext.booking.finance.spi.RefundResult;
import com.explorenext.booking.finance.spi.WebhookParseResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Lifecycle coverage for the mock gateway (sync capture) and shared status transitions.
 */
class PaymentLifecycleTest {

    private final MockPaymentProvider mock = new MockPaymentProvider(new ObjectMapper());

    @Test
    void successfulPayment_mockCapturesImmediately() {
        PaymentIntentResult intent = mock.createPaymentIntent(
                new PaymentIntentRequest(UUID.randomUUID(), BigDecimal.valueOf(1500), "INR", "idem-ok", Map.of()));
        assertEquals("CAPTURED", intent.status());
        assertTrue(intent.isImmediatelyCaptured());
        assertNotNull(intent.providerPaymentId());
        assertNotNull(intent.providerOrderId());
    }

    @Test
    void fullRefund_returnsProviderRefundId() {
        PaymentIntentResult intent = mock.createPaymentIntent(
                new PaymentIntentRequest(UUID.randomUUID(), BigDecimal.valueOf(1000), "INR", "idem-rf", Map.of()));
        RefundResult refund = mock.refundPayment(intent.providerPaymentId(), BigDecimal.valueOf(1000), "full");
        assertEquals("REFUNDED", refund.status());
        assertEquals(0, refund.amount().compareTo(BigDecimal.valueOf(1000)));
        assertTrue(refund.providerRefundId().startsWith("mock_refund_"));
    }

    @Test
    void partialRefund_amountPreserved() {
        PaymentIntentResult intent = mock.createPaymentIntent(
                new PaymentIntentRequest(UUID.randomUUID(), BigDecimal.valueOf(1000), "INR", "idem-pr", Map.of()));
        RefundResult refund = mock.refundPayment(intent.providerPaymentId(), BigDecimal.valueOf(250), "partial");
        assertEquals(0, refund.amount().compareTo(BigDecimal.valueOf(250)));
    }

    @Test
    void invalidWebhookSignature_rejected() {
        assertFalse(mock.verifyWebhookSignature("{}", "wrong", "secret"));
    }

    @Test
    void validWebhookSignature_accepted() {
        assertTrue(mock.verifyWebhookSignature("{}", "mock-sig", "any"));
    }

    @Test
    void duplicateWebhookEventIds_areDistinctKeys() {
        // Event-id uniqueness is enforced at the DB layer; here we assert parse stability.
        WebhookParseResult a = mock.parseWebhook(
                "{\"eventId\":\"evt_dup\",\"eventType\":\"payment.captured\",\"providerPaymentId\":\"p1\",\"status\":\"CAPTURED\",\"amount\":10}");
        WebhookParseResult b = mock.parseWebhook(
                "{\"eventId\":\"evt_dup\",\"eventType\":\"payment.captured\",\"providerPaymentId\":\"p1\",\"status\":\"CAPTURED\",\"amount\":10}");
        assertEquals(a.eventId(), b.eventId());
    }

    @Test
    void paymentStatus_includesCancelled() {
        assertNotNull(FinancePaymentStatus.valueOf("CANCELLED"));
        assertNotNull(FinancePaymentStatus.valueOf("PENDING"));
        assertNotNull(FinancePaymentStatus.valueOf("CAPTURED"));
        assertNotNull(FinancePaymentStatus.valueOf("FAILED"));
        assertNotNull(FinancePaymentStatus.valueOf("REFUNDED"));
        assertNotNull(FinancePaymentStatus.valueOf("PARTIALLY_REFUNDED"));
    }

    @Test
    void amountMinor_conversionForCheckout() {
        BigDecimal amount = new BigDecimal("1999.50");
        long paise = amount.movePointRight(2).longValueExact();
        assertEquals(199950L, paise);
    }
}
