package com.explorenext.booking.finance.checkout;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.finance.audit.FinanceAuditService;
import com.explorenext.booking.finance.dto.response.OrderResponse;
import com.explorenext.booking.finance.dto.response.PaymentCheckoutDetails;
import com.explorenext.booking.finance.dto.response.PaymentResponse;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.order.OrderService;
import com.explorenext.booking.finance.payment.PaymentProviderSelector;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Replay of booking create must not create a second payment — checkout keys are booking-scoped.
 */
@ExtendWith(MockitoExtension.class)
class BookingCheckoutPaymentDuplicationTest {

    @Mock OrderService orderService;
    @Mock PaymentService paymentService;
    @Mock FinanceOrderRepository orderRepository;
    @Mock FinancePaymentRepository paymentRepository;
    @Mock FinanceAuditService auditService;
    @Mock AppProperties appProperties;
    @Mock PaymentProviderSelector paymentProviderSelector;
    @Mock AppProperties.PaymentProperties paymentProperties;

    private BookingCheckoutService checkoutService;

    @BeforeEach
    void setUp() {
        when(appProperties.getPayment()).thenReturn(paymentProperties);
        when(paymentProperties.getCheckoutTimeoutMinutes()).thenReturn(15);
        when(paymentProviderSelector.resolve(null)).thenReturn(PaymentProviderType.RAZORPAY);
        checkoutService = new BookingCheckoutService(
                orderService, paymentService, orderRepository, paymentRepository,
                auditService, appProperties, paymentProviderSelector);
    }

    @Test
    void startCheckoutTwice_usesSamePaymentIdempotencyKey() {
        UUID bookingId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();

        OrderResponse order = OrderResponse.builder()
                .id(orderId)
                .orderNumber("ORD-1")
                .build();
        PaymentResponse payment = PaymentResponse.builder()
                .id(paymentId)
                .provider(PaymentProviderType.RAZORPAY)
                .status(FinancePaymentStatus.PENDING)
                .amount(BigDecimal.TEN)
                .currency("INR")
                .build();

        when(orderService.createOrder(PlatformEntityType.TAXI, bookingId, userId)).thenReturn(order);
        when(paymentService.initiatePayment(eq(orderId), eq(userId), eq(PaymentProviderType.RAZORPAY),
                any(), eq("CHECKOUT"))).thenReturn(payment);

        PaymentCheckoutDetails first = checkoutService.startCheckout(PlatformEntityType.TAXI, bookingId, userId);
        PaymentCheckoutDetails second = checkoutService.startCheckout(PlatformEntityType.TAXI, bookingId, userId);

        assertThat(first.getPaymentId()).isEqualTo(paymentId);
        assertThat(second.getPaymentId()).isEqualTo(paymentId);

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(paymentService, times(2)).initiatePayment(
                eq(orderId), eq(userId), eq(PaymentProviderType.RAZORPAY),
                keyCaptor.capture(), eq("CHECKOUT"));
        assertThat(keyCaptor.getAllValues()).containsOnly("checkout-TAXI-" + bookingId);
    }
}
