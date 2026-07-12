package com.explorenext.booking.finance.payment;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.audit.FinanceAuditService;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.idempotency.IdempotencyService;
import com.explorenext.booking.finance.invoice.InvoiceService;
import com.explorenext.booking.finance.order.OrderService;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.finance.repository.FinanceRefundApplicationRepository;
import com.explorenext.booking.finance.settlement.SettlementService;
import com.explorenext.booking.finance.spi.PaymentProvider;
import com.explorenext.booking.finance.spi.PaymentProviderRegistry;
import com.explorenext.booking.finance.spi.RefundResult;
import com.explorenext.booking.platform.entity.PlatformRefund;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.enums.RefundType;
import com.explorenext.booking.platform.repository.PlatformRefundRepository;
import com.explorenext.booking.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminRetryRefundIdempotencyTest {

    @Mock IdempotencyService idempotencyService;
    @Mock FinancePaymentRepository paymentRepository;
    @Mock FinanceOrderRepository orderRepository;
    @Mock PaymentProviderRegistry providerRegistry;
    @Mock OrderService orderService;
    @Mock SettlementService settlementService;
    @Mock InvoiceService invoiceService;
    @Mock NotificationService notificationService;
    @Mock FinanceAuditService auditService;
    @Mock com.explorenext.booking.config.AppProperties appProperties;
    @Mock PaymentProviderSelector paymentProviderSelector;
    @Mock ObjectProvider<com.explorenext.booking.finance.checkout.BookingPaymentBridge> bookingPaymentBridge;
    @Mock io.micrometer.core.instrument.MeterRegistry meterRegistry;
    @Mock FinanceRefundApplicationRepository refundApplicationRepository;
    @Mock PlatformRefundRepository platformRefundRepository;
    @Mock PaymentProvider gateway;

    @InjectMocks PaymentService paymentService;

    @Test
    void adminRetry_reusesOriginalIdempotencyKey() {
        FinancePayment payment = payment();
        PlatformRefund refund = platformRefund(payment.getId(), "cancel-refund-hotel-" + UUID.randomUUID(), RefundStatus.FAILED);
        when(paymentRepository.findByIdAndDeletedFalse(payment.getId())).thenReturn(Optional.of(payment));
        when(platformRefundRepository.findByFinancePaymentIdAndDeletedFalseOrderByCreatedAtDesc(payment.getId()))
                .thenReturn(List.of(refund));
        when(providerRegistry.getByType(PaymentProviderType.MOCK)).thenReturn(gateway);
        when(gateway.refundPayment(eq("pay_1"), any(), any(), eq(refund.getIdempotencyKey())))
                .thenReturn(new RefundResult("rfnd_1", "REFUNDED", new BigDecimal("500")));
        when(refundApplicationRepository.existsByProviderRefundIdAndDeletedFalse("rfnd_1")).thenReturn(false);
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(refundApplicationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        paymentService.adminRetryRefund(payment.getId(), new BigDecimal("500"), "Admin retry");

        verify(gateway).refundPayment(eq("pay_1"), eq(new BigDecimal("500")), eq("Admin retry"),
                eq(refund.getIdempotencyKey()));
        verify(gateway, times(1)).refundPayment(any(), any(), any(), any());
    }

    @Test
    void adminRetry_repeatedCalls_sameKey() {
        FinancePayment payment = payment();
        PlatformRefund refund = platformRefund(payment.getId(), "cancel-refund-bus-stable", RefundStatus.PROCESSING);
        when(paymentRepository.findByIdAndDeletedFalse(payment.getId())).thenReturn(Optional.of(payment));
        when(platformRefundRepository.findByFinancePaymentIdAndDeletedFalseOrderByCreatedAtDesc(payment.getId()))
                .thenReturn(List.of(refund));
        when(providerRegistry.getByType(PaymentProviderType.MOCK)).thenReturn(gateway);
        when(gateway.refundPayment(any(), any(), any(), eq("cancel-refund-bus-stable")))
                .thenReturn(new RefundResult("rfnd_1", "PROCESSING", new BigDecimal("500")));

        paymentService.adminRetryRefund(payment.getId(), new BigDecimal("500"), "retry-1");
        paymentService.adminRetryRefund(payment.getId(), new BigDecimal("500"), "retry-2");

        verify(gateway, times(2)).refundPayment(any(), any(), any(), eq("cancel-refund-bus-stable"));
    }

    @Test
    void adminRetry_legacyNullKey_movesToManualReview_noProviderCall() {
        FinancePayment payment = payment();
        PlatformRefund refund = platformRefund(payment.getId(), null, RefundStatus.FAILED);
        when(paymentRepository.findByIdAndDeletedFalse(payment.getId())).thenReturn(Optional.of(payment));
        when(platformRefundRepository.findByFinancePaymentIdAndDeletedFalseOrderByCreatedAtDesc(payment.getId()))
                .thenReturn(List.of(refund));

        assertThatThrownBy(() -> paymentService.adminRetryRefund(payment.getId(), new BigDecimal("500"), "retry"))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("MANUAL_REVIEW");

        assertThat(refund.getStatus()).isEqualTo(RefundStatus.MANUAL_REVIEW);
        verify(gateway, never()).refundPayment(any(), any(), any(), any());
        verify(platformRefundRepository).save(refund);
    }

    @Test
    void processRefundWithoutKey_rejected() {
        assertThatThrownBy(() -> paymentService.processRefund(UUID.randomUUID(), new BigDecimal("1"), "x"))
                .isInstanceOf(BookingException.class)
                .extracting(ex -> ((BookingException) ex).getErrorCode())
                .isEqualTo("REFUND_IDEMPOTENCY_REQUIRED");
    }

    @Test
    void concurrentAdminRetry_sameKeyOnly() throws Exception {
        FinancePayment payment = payment();
        PlatformRefund refund = platformRefund(payment.getId(), "cancel-refund-concurrent", RefundStatus.FAILED);
        when(paymentRepository.findByIdAndDeletedFalse(payment.getId())).thenReturn(Optional.of(payment));
        when(platformRefundRepository.findByFinancePaymentIdAndDeletedFalseOrderByCreatedAtDesc(payment.getId()))
                .thenReturn(List.of(refund));
        when(providerRegistry.getByType(PaymentProviderType.MOCK)).thenReturn(gateway);
        AtomicInteger calls = new AtomicInteger();
        doAnswer(inv -> {
            calls.incrementAndGet();
            return new RefundResult("rfnd_c", "PROCESSING", new BigDecimal("500"));
        }).when(gateway).refundPayment(any(), any(), any(), eq("cancel-refund-concurrent"));

        var pool = Executors.newFixedThreadPool(4);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(4);
        for (int i = 0; i < 4; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    paymentService.adminRetryRefund(payment.getId(), new BigDecimal("500"), "concurrent");
                } catch (Exception ignored) {
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        done.await();
        pool.shutdown();

        verify(gateway, atLeast(1)).refundPayment(any(), any(), any(), eq("cancel-refund-concurrent"));
        verify(gateway, never()).refundPayment(any(), any(), any(), isNull());
        assertThat(calls.get()).isGreaterThanOrEqualTo(1);
    }

    private FinancePayment payment() {
        FinancePayment p = FinancePayment.builder()
                .orderId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .amount(new BigDecimal("500"))
                .refundedAmount(BigDecimal.ZERO)
                .currency("INR")
                .provider(PaymentProviderType.MOCK)
                .providerPaymentId("pay_1")
                .status(FinancePaymentStatus.CAPTURED)
                .build();
        p.setId(UUID.randomUUID());
        return p;
    }

    private PlatformRefund platformRefund(UUID paymentId, String key, RefundStatus status) {
        PlatformRefund r = PlatformRefund.builder()
                .entityType(PlatformEntityType.HOTEL)
                .bookingId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .currency("INR")
                .paidAmount(new BigDecimal("500"))
                .requestedAmount(new BigDecimal("500"))
                .approvedAmount(new BigDecimal("500"))
                .type(RefundType.FULL)
                .status(status)
                .financePaymentId(paymentId)
                .idempotencyKey(key)
                .build();
        r.setId(UUID.randomUUID());
        return r;
    }
}
