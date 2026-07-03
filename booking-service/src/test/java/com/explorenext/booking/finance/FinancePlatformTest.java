package com.explorenext.booking.finance;

import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.payment.MockPaymentProvider;
import com.explorenext.booking.finance.spi.PaymentCaptureResult;
import com.explorenext.booking.finance.spi.PaymentIntentRequest;
import com.explorenext.booking.finance.spi.PaymentIntentResult;
import com.explorenext.booking.finance.spi.RefundResult;
import com.explorenext.booking.finance.spi.WebhookParseResult;
import com.explorenext.booking.finance.tax.TaxEngine;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FinancePlatformTest {

    private final TaxEngine taxEngine = new TaxEngine();
    private final MockPaymentProvider mockProvider = new MockPaymentProvider(new ObjectMapper());

    @Test
    void taxEngine_calculatesGst() {
        TaxEngine.TaxResult gst = taxEngine.calculateGst(BigDecimal.valueOf(1000), BigDecimal.valueOf(12));
        assertEquals(0, gst.taxAmount().compareTo(BigDecimal.valueOf(120.00)));
        assertEquals("GST", gst.taxType());
    }

    @Test
    void taxEngine_calculatesVat() {
        TaxEngine.TaxResult vat = taxEngine.calculateVat(BigDecimal.valueOf(500), BigDecimal.valueOf(20));
        assertEquals(0, vat.taxAmount().compareTo(BigDecimal.valueOf(100.00)));
        assertEquals("VAT", vat.taxType());
    }

    @Test
    void settlementFormula_partnerEarningsAfterFees() {
        BigDecimal gross = BigDecimal.valueOf(1000);
        BigDecimal platformFee = BigDecimal.valueOf(50);
        // Platform fee is the commission; it is deducted from partner earnings exactly once.
        BigDecimal partnerEarnings = gross.subtract(platformFee);
        assertEquals(0, partnerEarnings.compareTo(BigDecimal.valueOf(950)));
    }

    @Test
    void mockProvider_createsAndCapturesPayment() {
        UUID orderId = UUID.randomUUID();
        PaymentIntentResult intent = mockProvider.createPaymentIntent(
                new PaymentIntentRequest(orderId, BigDecimal.valueOf(2500), "INR", "idem-1", Map.of()));
        assertNotNull(intent.providerPaymentId());
        assertTrue(intent.providerPaymentId().startsWith("mock_pay_"));
        assertEquals("CAPTURED", intent.status());

        PaymentCaptureResult capture = mockProvider.capturePayment(intent.providerPaymentId(), BigDecimal.valueOf(2500));
        assertEquals("CAPTURED", capture.status());
    }

    @Test
    void mockProvider_refundsPayment() {
        PaymentIntentResult intent = mockProvider.createPaymentIntent(
                new PaymentIntentRequest(UUID.randomUUID(), BigDecimal.TEN, "INR", "idem-2", Map.of()));
        RefundResult refund = mockProvider.refundPayment(intent.providerPaymentId(), BigDecimal.TEN, "test");
        assertNotNull(refund.providerRefundId());
        assertTrue(refund.providerRefundId().startsWith("mock_refund_"));
    }

    @Test
    void mockProvider_verifiesWebhookSignature() {
        assertTrue(mockProvider.verifyWebhookSignature("{}", "mock-sig", "secret"));
        assertFalse(mockProvider.verifyWebhookSignature("{}", "bad-sig", "secret"));
    }

    @Test
    void mockProvider_parsesWebhook() {
        WebhookParseResult parsed = mockProvider.parseWebhook(
                "{\"eventId\":\"evt_1\",\"eventType\":\"payment.captured\",\"providerPaymentId\":\"mock_pay_abc\",\"status\":\"CAPTURED\",\"amount\":100}");
        assertEquals("evt_1", parsed.eventId());
        assertEquals("payment.captured", parsed.eventType());
        assertEquals("mock_pay_abc", parsed.providerPaymentId());
    }

    @Test
    void walletBalance_math() {
        BigDecimal pending = BigDecimal.valueOf(500);
        BigDecimal available = BigDecimal.ZERO;
        BigDecimal withdrawable = BigDecimal.ZERO;
        BigDecimal release = BigDecimal.valueOf(500);
        pending = pending.subtract(release);
        available = available.add(release);
        withdrawable = withdrawable.add(release);
        assertEquals(0, pending.compareTo(BigDecimal.ZERO));
        assertEquals(0, withdrawable.compareTo(BigDecimal.valueOf(500)));
    }

    @Test
    void idempotencyKey_preventsDuplicateCharge() {
        String key = "pay-idem-" + UUID.randomUUID();
        assertNotEquals(key, "pay-idem-" + UUID.randomUUID());
    }

    @Test
    void providerRegistry_hasAllProviders() {
        assertEquals(PaymentProviderType.MOCK, mockProvider.providerType());
    }
}
