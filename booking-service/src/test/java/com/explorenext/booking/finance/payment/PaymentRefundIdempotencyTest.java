package com.explorenext.booking.finance.payment;

import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.entity.FinanceRefundApplication;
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
import com.explorenext.booking.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentRefundIdempotencyTest {

    @Mock IdempotencyService idempotencyService;
    @Mock FinancePaymentRepository paymentRepository;
    @Mock FinanceOrderRepository orderRepository;
    @Mock PaymentProviderRegistry providerRegistry;
    @Mock OrderService orderService;
    @Mock SettlementService settlementService;
    @Mock InvoiceService invoiceService;
    @Mock NotificationService notificationService;
    @Mock com.explorenext.booking.finance.audit.FinanceAuditService auditService;
    @Mock com.explorenext.booking.config.AppProperties appProperties;
    @Mock PaymentProviderSelector paymentProviderSelector;
    @Mock ObjectProvider<com.explorenext.booking.finance.checkout.BookingPaymentBridge> bookingPaymentBridge;
    @Mock io.micrometer.core.instrument.MeterRegistry meterRegistry;
    @Mock FinanceRefundApplicationRepository refundApplicationRepository;
    @Mock com.explorenext.booking.platform.repository.PlatformRefundRepository platformRefundRepository;
    @Mock PaymentProvider gateway;

    @InjectMocks PaymentService paymentService;

    @Test
    void applyRefundLedger_skipsDuplicateProviderRefundId() {
        FinancePayment payment = payment(new BigDecimal("100"), BigDecimal.ZERO);
        when(refundApplicationRepository.existsByProviderRefundIdAndDeletedFalse("rfnd_dup")).thenReturn(true);
        when(paymentRepository.findById(payment.getId())).thenReturn(Optional.of(payment));

        FinancePayment result = paymentService.applyRefundLedger(
                payment, new BigDecimal("100"), "rfnd_dup", "WEBHOOK", null, true);

        assertThat(result.getRefundedAmount()).isEqualByComparingTo("0");
        verify(settlementService, never()).reverseSettlement(any(), any());
        verify(refundApplicationRepository, never()).save(any());
    }

    @Test
    void processRefundWithResult_doesNotLedgerUntilConfirmed() {
        FinancePayment payment = payment(new BigDecimal("100"), BigDecimal.ZERO);
        when(paymentRepository.findByIdAndDeletedFalse(payment.getId())).thenReturn(Optional.of(payment));
        when(providerRegistry.getByType(PaymentProviderType.MOCK)).thenReturn(gateway);
        when(gateway.refundPayment(any(), any(), any(), any()))
                .thenReturn(new RefundResult("rfnd_p", "PROCESSING", new BigDecimal("100")));

        RefundResult result = paymentService.processRefundWithResult(
                payment.getId(), new BigDecimal("100"), "reason", "idem-1", null);

        assertThat(result.status()).isEqualTo("PROCESSING");
        verify(settlementService, never()).reverseSettlement(any(), any());
        verify(refundApplicationRepository, never()).save(any());
    }

    @Test
    void processRefundWithResult_ledgersOnConfirmed() {
        FinancePayment payment = payment(new BigDecimal("100"), BigDecimal.ZERO);
        when(paymentRepository.findByIdAndDeletedFalse(payment.getId())).thenReturn(Optional.of(payment));
        when(providerRegistry.getByType(PaymentProviderType.MOCK)).thenReturn(gateway);
        when(gateway.refundPayment(any(), any(), any(), any()))
                .thenReturn(new RefundResult("rfnd_ok", "REFUNDED", new BigDecimal("100")));
        when(refundApplicationRepository.existsByProviderRefundIdAndDeletedFalse("rfnd_ok")).thenReturn(false);
        when(refundApplicationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepository.findByIdAndDeletedFalse(any())).thenReturn(Optional.empty());

        paymentService.processRefundWithResult(payment.getId(), new BigDecimal("100"), "reason", "idem-2", null);

        verify(settlementService).reverseSettlement(eq(payment.getOrderId()), eq(new BigDecimal("100")));
        verify(orderService).markRefunded(payment.getOrderId());
        ArgumentCaptor<FinanceRefundApplication> captor = ArgumentCaptor.forClass(FinanceRefundApplication.class);
        verify(refundApplicationRepository).save(captor.capture());
        assertThat(captor.getValue().getProviderRefundId()).isEqualTo("rfnd_ok");
    }

    private FinancePayment payment(BigDecimal amount, BigDecimal refunded) {
        FinancePayment p = FinancePayment.builder()
                .orderId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .provider(PaymentProviderType.MOCK)
                .providerPaymentId("pay_x")
                .amount(amount)
                .refundedAmount(refunded)
                .currency("INR")
                .status(FinancePaymentStatus.CAPTURED)
                .build();
        p.setId(UUID.randomUUID());
        return p;
    }
}
