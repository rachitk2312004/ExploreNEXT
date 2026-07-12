package com.explorenext.booking.platform.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.finance.spi.RefundResult;
import com.explorenext.booking.platform.entity.PlatformRefund;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.repository.PlatformRefundRepository;
import com.explorenext.booking.platform.spi.BookingCancellationRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefundReconciliationServiceTest {

    @Mock PlatformRefundRepository refundRepository;
    @Mock FinancePaymentRepository paymentRepository;
    @Mock PaymentService paymentService;
    @Mock BookingCancellationRegistry cancellationRegistry;

    private RefundReconciliationService service;
    private AppProperties props;

    @BeforeEach
    void setUp() {
        props = new AppProperties();
        props.getRefund().setReconciliationStaleMinutes(15);
        service = new RefundReconciliationService(
                refundRepository, paymentRepository, paymentService, cancellationRegistry, props);
    }

    @Test
    void afterBatchFailure_staleProcessingWithoutProviderId_retriesThenManualReviewOnProviderError() {
        UUID paymentId = UUID.randomUUID();
        PlatformRefund refund = PlatformRefund.builder()
                .entityType(PlatformEntityType.BUS)
                .bookingId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .paidAmount(new BigDecimal("500"))
                .approvedAmount(new BigDecimal("500"))
                .status(RefundStatus.PROCESSING)
                .financePaymentId(paymentId)
                .idempotencyKey("cancel-refund-bus-" + UUID.randomUUID())
                .currency("INR")
                .build();
        refund.setId(UUID.randomUUID());
        refund.setUpdatedAt(Instant.now().minus(20, ChronoUnit.MINUTES));

        FinancePayment payment = FinancePayment.builder()
                .amount(new BigDecimal("500"))
                .refundedAmount(BigDecimal.ZERO)
                .status(FinancePaymentStatus.CAPTURED)
                .currency("INR")
                .build();
        payment.setId(paymentId);

        when(refundRepository.findByStatusInAndDeletedFalseAndUpdatedAtBefore(any(), any()))
                .thenReturn(List.of(refund));
        when(paymentRepository.findByIdAndDeletedFalse(paymentId)).thenReturn(Optional.of(payment));
        when(paymentService.processRefundWithResult(any(), any(), any(), any(), any()))
                .thenThrow(new BookingException("provider timeout", HttpStatus.BAD_GATEWAY));
        when(refundRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        int updated = service.reconcileStale();

        assertThat(updated).isEqualTo(1);
        assertThat(refund.getStatus()).isEqualTo(RefundStatus.MANUAL_REVIEW);
        verify(paymentService, times(1)).processRefundWithResult(
                eq(paymentId), eq(new BigDecimal("500")), any(),
                eq(refund.getIdempotencyKey()), eq(refund.getId()));
    }

    @Test
    void reconcile_skipsWhenProviderRefundIdAlreadyPresent() {
        PlatformRefund refund = PlatformRefund.builder()
                .status(RefundStatus.PROCESSING)
                .providerRefundId("rfnd_existing")
                .approvedAmount(new BigDecimal("100"))
                .build();
        refund.setId(UUID.randomUUID());
        refund.setUpdatedAt(Instant.now().minus(30, ChronoUnit.MINUTES));

        when(refundRepository.findByStatusInAndDeletedFalseAndUpdatedAtBefore(any(), any()))
                .thenReturn(List.of(refund));

        int updated = service.reconcileStale();

        assertThat(updated).isEqualTo(0);
        verify(paymentService, never()).processRefundWithResult(any(), any(), any(), any(), any());
    }
}
