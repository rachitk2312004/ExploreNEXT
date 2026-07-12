package com.explorenext.booking.platform.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.enums.FinanceOrderStatus;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.order.OrderService;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.spi.RefundResult;
import com.explorenext.booking.platform.dto.CancellationResult;
import com.explorenext.booking.platform.entity.PlatformRefund;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.repository.PlatformRefundRepository;
import com.explorenext.booking.platform.spi.BookingCancellationHandler;
import com.explorenext.booking.platform.spi.BookingCancellationRegistry;
import com.explorenext.booking.platform.spi.RefundSourceRegistry;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class CancellationRefundServiceTest {

    @Mock BookingCancellationRegistry cancellationRegistry;
    @Mock BookingCancellationHandler cancellationHandler;
    @Mock RefundSourceRegistry sourceRegistry;
    @Mock PlatformRefundRepository refundRepository;
    @Mock FinanceOrderRepository orderRepository;
    @Mock PaymentService paymentService;
    @Mock OrderService orderService;
    @Mock NotificationService notificationService;
    @Mock RefundAuthorization refundAuthorization;

    private CancellationRefundService service;
    private AppProperties appProperties;
    private UUID bookingId;
    private UUID userId;
    private UUID partnerId;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        service = new CancellationRefundService(
                cancellationRegistry, sourceRegistry, refundRepository, orderRepository,
                paymentService, orderService, notificationService, new ObjectMapper(), appProperties,
                refundAuthorization);
        bookingId = UUID.randomUUID();
        userId = UUID.randomUUID();
        partnerId = UUID.randomUUID();
        lenient().when(cancellationRegistry.require(PlatformEntityType.HOTEL)).thenReturn(cancellationHandler);
        lenient().doNothing().when(refundAuthorization).assertCanAccessQuote(any(), any());
    }

    @Test
    void unpaidCancel_marksNotRequiredWithoutProviderCall() {
        stubQuote(new BigDecimal("1000.00"), new BigDecimal("1000.00"));
        when(refundRepository.findByIdempotencyKeyAndDeletedFalse(any())).thenReturn(Optional.empty());
        when(refundRepository.findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.empty());
        when(cancellationHandler.cancel(any(), any(), any(), any())).thenReturn(true);
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(any(), any())).thenReturn(Optional.empty());
        when(refundRepository.save(any())).thenAnswer(inv -> {
            PlatformRefund r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        CancellationResult result = service.cancelAsGuest(PlatformEntityType.HOTEL, bookingId, userId, "changed plans");

        assertThat(result.getRefundStatus()).isEqualTo(RefundStatus.NOT_REQUIRED);
        assertThat(result.getRefundAmount()).isEqualByComparingTo("0");
        verify(paymentService, never()).processRefundWithResult(any(), any(), any(), any(), any());
        verify(cancellationHandler).cancel(eq(bookingId), eq(userId),
                eq(BookingCancellationHandler.CancellationActor.GUEST), any());
    }

    @Test
    void capturedFullRefund_marksRefunded() {
        stubQuote(new BigDecimal("1000.00"), new BigDecimal("1000.00"));
        FinanceOrder order = order(FinanceOrderStatus.PAID);
        FinancePayment payment = captured(order.getId(), new BigDecimal("1000.00"));
        when(refundRepository.findByIdempotencyKeyAndDeletedFalse(any())).thenReturn(Optional.empty());
        when(refundRepository.findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.empty());
        when(cancellationHandler.cancel(any(), any(), any(), any())).thenReturn(true);
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(any(), any())).thenReturn(Optional.of(order));
        when(paymentService.findCapturedForOrder(order.getId())).thenReturn(payment);
        when(refundRepository.save(any())).thenAnswer(inv -> {
            PlatformRefund r = inv.getArgument(0);
            if (r.getId() == null) r.setId(UUID.randomUUID());
            return r;
        });
        when(paymentService.processRefundWithResult(any(), any(), any(), any(), any()))
                .thenReturn(new RefundResult("rfnd_1", "REFUNDED", new BigDecimal("1000.00")));

        CancellationResult result = service.cancelAsGuest(PlatformEntityType.HOTEL, bookingId, userId, "full");

        assertThat(result.getRefundStatus()).isEqualTo(RefundStatus.REFUNDED);
        assertThat(result.getRefundAmount()).isEqualByComparingTo("1000.00");
        verify(cancellationHandler).markRefunded(bookingId);
        verify(paymentService).processRefundWithResult(eq(payment.getId()), eq(new BigDecimal("1000.00")),
                any(), anyString(), any());
    }

    @Test
    void partialRefund_capsToPolicyAmount() {
        stubQuote(new BigDecimal("1000.00"), new BigDecimal("500.00"));
        FinanceOrder order = order(FinanceOrderStatus.PAID);
        FinancePayment payment = captured(order.getId(), new BigDecimal("1000.00"));
        when(refundRepository.findByIdempotencyKeyAndDeletedFalse(any())).thenReturn(Optional.empty());
        when(refundRepository.findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.empty());
        when(cancellationHandler.cancel(any(), any(), any(), any())).thenReturn(true);
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(any(), any())).thenReturn(Optional.of(order));
        when(paymentService.findCapturedForOrder(order.getId())).thenReturn(payment);
        when(refundRepository.save(any())).thenAnswer(inv -> {
            PlatformRefund r = inv.getArgument(0);
            if (r.getId() == null) r.setId(UUID.randomUUID());
            return r;
        });
        when(paymentService.processRefundWithResult(any(), any(), any(), any(), any()))
                .thenReturn(new RefundResult("rfnd_p", "REFUNDED", new BigDecimal("500.00")));

        CancellationResult result = service.cancelAsGuest(PlatformEntityType.HOTEL, bookingId, userId, "partial");

        assertThat(result.getRefundStatus()).isEqualTo(RefundStatus.PARTIALLY_REFUNDED);
        assertThat(result.getRefundAmount()).isEqualByComparingTo("500.00");
        verify(cancellationHandler, never()).markRefunded(any());
    }

    @Test
    void nonRefundable_notRequired() {
        stubQuote(new BigDecimal("1000.00"), BigDecimal.ZERO);
        FinanceOrder order = order(FinanceOrderStatus.PAID);
        FinancePayment payment = captured(order.getId(), new BigDecimal("1000.00"));
        when(refundRepository.findByIdempotencyKeyAndDeletedFalse(any())).thenReturn(Optional.empty());
        when(refundRepository.findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.empty());
        when(cancellationHandler.cancel(any(), any(), any(), any())).thenReturn(true);
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(any(), any())).thenReturn(Optional.of(order));
        when(paymentService.findCapturedForOrder(order.getId())).thenReturn(payment);
        when(refundRepository.save(any())).thenAnswer(inv -> {
            PlatformRefund r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        CancellationResult result = service.cancelAsGuest(PlatformEntityType.HOTEL, bookingId, userId, "late");

        assertThat(result.getRefundStatus()).isEqualTo(RefundStatus.NOT_REQUIRED);
        verify(paymentService, never()).processRefundWithResult(any(), any(), any(), any(), any());
    }

    @Test
    void duplicateCancel_returnsExistingRefund() {
        stubQuote(new BigDecimal("100"), new BigDecimal("100"));
        PlatformRefund existing = PlatformRefund.builder()
                .entityType(PlatformEntityType.HOTEL)
                .bookingId(bookingId)
                .userId(userId)
                .paidAmount(new BigDecimal("100"))
                .requestedAmount(new BigDecimal("100"))
                .approvedAmount(new BigDecimal("100"))
                .status(RefundStatus.REFUNDED)
                .currency("INR")
                .build();
        existing.setId(UUID.randomUUID());
        when(refundRepository.findByIdempotencyKeyAndDeletedFalse(any())).thenReturn(Optional.of(existing));
        when(cancellationHandler.cancel(any(), any(), any(), any())).thenReturn(false);

        CancellationResult first = service.cancelAsGuest(PlatformEntityType.HOTEL, bookingId, userId, "again");
        CancellationResult second = service.cancelAsGuest(PlatformEntityType.HOTEL, bookingId, userId, "again");

        assertThat(first.getRefundId()).isEqualTo(existing.getId());
        assertThat(second.getRefundId()).isEqualTo(existing.getId());
        verify(paymentService, never()).processRefundWithResult(any(), any(), any(), any(), any());
    }

    @Test
    void ownershipIdor_rejected() {
        stubQuote(new BigDecimal("100"), new BigDecimal("100"));
        UUID otherUser = UUID.randomUUID();

        assertThatThrownBy(() -> service.cancelAsGuest(PlatformEntityType.HOTEL, bookingId, otherUser, "x"))
                .isInstanceOf(com.explorenext.booking.exception.BookingException.class)
                .hasMessageContaining("own bookings");
        verify(cancellationHandler, never()).cancel(any(), any(), any(), any());
    }

    @Test
    void providerTimeout_movesToManualReview() {
        stubQuote(new BigDecimal("1000.00"), new BigDecimal("1000.00"));
        FinanceOrder order = order(FinanceOrderStatus.PAID);
        FinancePayment payment = captured(order.getId(), new BigDecimal("1000.00"));
        when(refundRepository.findByIdempotencyKeyAndDeletedFalse(any())).thenReturn(Optional.empty());
        when(refundRepository.findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.empty());
        when(cancellationHandler.cancel(any(), any(), any(), any())).thenReturn(true);
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(any(), any())).thenReturn(Optional.of(order));
        when(paymentService.findCapturedForOrder(order.getId())).thenReturn(payment);
        when(refundRepository.save(any())).thenAnswer(inv -> {
            PlatformRefund r = inv.getArgument(0);
            if (r.getId() == null) r.setId(UUID.randomUUID());
            return r;
        });
        when(paymentService.processRefundWithResult(any(), any(), any(), any(), any()))
                .thenThrow(new com.explorenext.booking.exception.BookingException(
                        "Razorpay unavailable", org.springframework.http.HttpStatus.BAD_GATEWAY));

        CancellationResult result = service.cancelAsGuest(PlatformEntityType.HOTEL, bookingId, userId, "timeout");

        assertThat(result.getRefundStatus()).isEqualTo(RefundStatus.MANUAL_REVIEW);
        assertThat(result.isBookingCancelled()).isTrue();
    }

    @Test
    void providerProcessing_staysProcessingWithoutMarkingRefunded() {
        stubQuote(new BigDecimal("1000.00"), new BigDecimal("1000.00"));
        FinanceOrder order = order(FinanceOrderStatus.PAID);
        FinancePayment payment = captured(order.getId(), new BigDecimal("1000.00"));
        when(refundRepository.findByIdempotencyKeyAndDeletedFalse(any())).thenReturn(Optional.empty());
        when(refundRepository.findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.empty());
        when(cancellationHandler.cancel(any(), any(), any(), any())).thenReturn(true);
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(any(), any())).thenReturn(Optional.of(order));
        when(paymentService.findCapturedForOrder(order.getId())).thenReturn(payment);
        when(refundRepository.save(any())).thenAnswer(inv -> {
            PlatformRefund r = inv.getArgument(0);
            if (r.getId() == null) r.setId(UUID.randomUUID());
            return r;
        });
        when(paymentService.processRefundWithResult(any(), any(), any(), any(), any()))
                .thenReturn(new RefundResult("rfnd_pending", "PROCESSING", new BigDecimal("1000.00")));

        CancellationResult result = service.cancelAsGuest(PlatformEntityType.HOTEL, bookingId, userId, "async");

        assertThat(result.getRefundStatus()).isEqualTo(RefundStatus.PROCESSING);
        verify(cancellationHandler, never()).markRefunded(any());
    }

    @Test
    void partnerCancel_usesFullCompensationNotGuestPenalty() {
        stubQuote(new BigDecimal("1000.00"), BigDecimal.ZERO); // guest policy would be 0
        FinanceOrder order = order(FinanceOrderStatus.PAID);
        FinancePayment payment = captured(order.getId(), new BigDecimal("1000.00"));
        when(refundRepository.findByIdempotencyKeyAndDeletedFalse(any())).thenReturn(Optional.empty());
        when(refundRepository.findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.empty());
        when(cancellationHandler.cancel(any(), any(), any(), any())).thenReturn(true);
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(any(), any())).thenReturn(Optional.of(order));
        when(paymentService.findCapturedForOrder(order.getId())).thenReturn(payment);
        when(refundRepository.save(any())).thenAnswer(inv -> {
            PlatformRefund r = inv.getArgument(0);
            if (r.getId() == null) r.setId(UUID.randomUUID());
            return r;
        });
        when(paymentService.processRefundWithResult(any(), any(), any(), any(), any()))
                .thenReturn(new RefundResult("rfnd_partner", "REFUNDED", new BigDecimal("1000.00")));

        CancellationResult result = service.cancelAsPartner(PlatformEntityType.HOTEL, bookingId, partnerId, "ops");

        assertThat(result.getRefundStatus()).isEqualTo(RefundStatus.REFUNDED);
        assertThat(result.getRefundAmount()).isEqualByComparingTo("1000.00");
        assertThat(result.getPolicyType()).isEqualTo("PARTNER_COMPENSATION");
        verify(paymentService).processRefundWithResult(eq(payment.getId()), eq(new BigDecimal("1000.00")),
                any(), anyString(), any());
    }

    @Test
    void guestCancel_appliesPolicyPenaltyUnlikePartner() {
        stubQuote(new BigDecimal("1000.00"), BigDecimal.ZERO);
        FinanceOrder order = order(FinanceOrderStatus.PAID);
        FinancePayment payment = captured(order.getId(), new BigDecimal("1000.00"));
        when(refundRepository.findByIdempotencyKeyAndDeletedFalse(any())).thenReturn(Optional.empty());
        when(refundRepository.findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.empty());
        when(cancellationHandler.cancel(any(), any(), any(), any())).thenReturn(true);
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(any(), any())).thenReturn(Optional.of(order));
        when(paymentService.findCapturedForOrder(order.getId())).thenReturn(payment);
        when(refundRepository.save(any())).thenAnswer(inv -> {
            PlatformRefund r = inv.getArgument(0);
            if (r.getId() == null) r.setId(UUID.randomUUID());
            return r;
        });

        CancellationResult guest = service.cancelAsGuest(PlatformEntityType.HOTEL, bookingId, userId, "late");

        assertThat(guest.getRefundStatus()).isEqualTo(RefundStatus.NOT_REQUIRED);
        assertThat(guest.getRefundAmount()).isEqualByComparingTo("0");
        assertThat(guest.getPolicyType()).isEqualTo("GUEST_CANCELLATION");
        verify(paymentService, never()).processRefundWithResult(any(), any(), any(), any(), any());
    }

    @Test
    void historicalSnapshot_preservedOnRefundRow() {
        stubQuote(new BigDecimal("1000.00"), new BigDecimal("500.00"));
        FinanceOrder order = order(FinanceOrderStatus.PAID);
        FinancePayment payment = captured(order.getId(), new BigDecimal("1000.00"));
        when(refundRepository.findByIdempotencyKeyAndDeletedFalse(any())).thenReturn(Optional.empty());
        when(refundRepository.findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.empty());
        when(cancellationHandler.cancel(any(), any(), any(), any())).thenReturn(true);
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(any(), any())).thenReturn(Optional.of(order));
        when(paymentService.findCapturedForOrder(order.getId())).thenReturn(payment);
        ArgumentCaptor<PlatformRefund> captor = ArgumentCaptor.forClass(PlatformRefund.class);
        when(refundRepository.save(any())).thenAnswer(inv -> {
            PlatformRefund r = inv.getArgument(0);
            if (r.getId() == null) r.setId(UUID.randomUUID());
            return r;
        });
        when(paymentService.processRefundWithResult(any(), any(), any(), any(), any()))
                .thenReturn(new RefundResult("rfnd_snap", "REFUNDED", new BigDecimal("500.00")));

        service.cancelAsGuest(PlatformEntityType.HOTEL, bookingId, userId, "snap");

        verify(refundRepository, atLeastOnce()).save(captor.capture());
        PlatformRefund saved = captor.getAllValues().stream()
                .filter(r -> r.getPolicySnapshotJson() != null)
                .findFirst()
                .orElseThrow();
        assertThat(saved.getPolicySnapshotJson()).contains("GUEST_CANCELLATION");
        assertThat(saved.getPolicySnapshotJson()).contains("500");
        assertThat(saved.getCancellationActor()).isEqualTo("GUEST");
    }

    @Test
    void webhookConfirm_updatesPlatformRefund() {
        PlatformRefund refund = PlatformRefund.builder()
                .entityType(PlatformEntityType.HOTEL)
                .bookingId(bookingId)
                .userId(userId)
                .paidAmount(new BigDecimal("200"))
                .approvedAmount(new BigDecimal("200"))
                .status(RefundStatus.PROCESSING)
                .providerRefundId("rfnd_wh")
                .currency("INR")
                .build();
        when(refundRepository.findByProviderRefundIdAndDeletedFalse("rfnd_wh")).thenReturn(Optional.of(refund));
        when(refundRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.onProviderRefundConfirmed("rfnd_wh", new BigDecimal("200"));

        assertThat(refund.getStatus()).isEqualTo(RefundStatus.REFUNDED);
        verify(cancellationHandler).markRefunded(bookingId);
    }

    private void stubQuote(BigDecimal paid, BigDecimal refundable) {
        when(sourceRegistry.quote(eq(PlatformEntityType.HOTEL), eq(bookingId)))
                .thenReturn(new RefundSourceResolver.RefundQuote(
                        bookingId, userId, partnerId, "INR", paid, refundable, "policy"));
    }

    private FinanceOrder order(FinanceOrderStatus status) {
        FinanceOrder order = FinanceOrder.builder()
                .entityType(PlatformEntityType.HOTEL)
                .bookingId(bookingId)
                .userId(userId)
                .partnerId(partnerId)
                .totalAmount(new BigDecimal("1000.00"))
                .currency("INR")
                .status(status)
                .build();
        order.setId(UUID.randomUUID());
        return order;
    }

    private FinancePayment captured(UUID orderId, BigDecimal amount) {
        FinancePayment payment = FinancePayment.builder()
                .orderId(orderId)
                .userId(userId)
                .provider(PaymentProviderType.MOCK)
                .providerPaymentId("pay_1")
                .amount(amount)
                .refundedAmount(BigDecimal.ZERO)
                .currency("INR")
                .status(FinancePaymentStatus.CAPTURED)
                .build();
        payment.setId(UUID.randomUUID());
        return payment;
    }
}
