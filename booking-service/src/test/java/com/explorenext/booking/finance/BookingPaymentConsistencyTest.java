package com.explorenext.booking.finance;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.checkout.BookingCheckoutService;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.enums.FinanceOrderStatus;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingPaymentConsistencyTest {

    @Mock FinanceOrderRepository orderRepository;
    @Mock FinancePaymentRepository paymentRepository;
    @Mock PaymentService paymentService;
    @Mock com.explorenext.booking.finance.order.OrderService orderService;
    @Mock com.explorenext.booking.finance.audit.FinanceAuditService auditService;
    @Mock com.explorenext.booking.config.AppProperties appProperties;
    @Mock com.explorenext.booking.finance.payment.PaymentProviderSelector paymentProviderSelector;

    @InjectMocks BookingCheckoutService checkoutService;

    @Test
    void requireCapturedPayment_rejectsWhenUnpaid() {
        UUID bookingId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        FinanceOrder order = FinanceOrder.builder()
                .orderNumber("ORD-1")
                .entityType(PlatformEntityType.HOTEL)
                .bookingId(bookingId)
                .userId(UUID.randomUUID())
                .partnerId(UUID.randomUUID())
                .currency("INR")
                .subtotal(java.math.BigDecimal.TEN)
                .couponAmount(java.math.BigDecimal.ZERO)
                .platformFee(java.math.BigDecimal.ZERO)
                .taxAmount(java.math.BigDecimal.ZERO)
                .totalAmount(java.math.BigDecimal.TEN)
                .status(FinanceOrderStatus.PENDING)
                .build();
        order.setId(orderId);
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(PlatformEntityType.HOTEL, bookingId))
                .thenReturn(Optional.of(order));
        when(paymentRepository.existsByOrderIdAndStatusAndDeletedFalse(orderId, FinancePaymentStatus.CAPTURED))
                .thenReturn(false);

        BookingException ex = assertThrows(BookingException.class,
                () -> checkoutService.requireCapturedPayment(PlatformEntityType.HOTEL, bookingId));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void requireCapturedPayment_allowsWhenCaptured() {
        UUID bookingId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        FinanceOrder order = FinanceOrder.builder()
                .orderNumber("ORD-1")
                .entityType(PlatformEntityType.HOTEL)
                .bookingId(bookingId)
                .userId(UUID.randomUUID())
                .partnerId(UUID.randomUUID())
                .currency("INR")
                .subtotal(java.math.BigDecimal.TEN)
                .couponAmount(java.math.BigDecimal.ZERO)
                .platformFee(java.math.BigDecimal.ZERO)
                .taxAmount(java.math.BigDecimal.ZERO)
                .totalAmount(java.math.BigDecimal.TEN)
                .status(FinanceOrderStatus.PAID)
                .build();
        order.setId(orderId);
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(PlatformEntityType.HOTEL, bookingId))
                .thenReturn(Optional.of(order));
        when(paymentRepository.existsByOrderIdAndStatusAndDeletedFalse(orderId, FinancePaymentStatus.CAPTURED))
                .thenReturn(true);

        assertDoesNotThrow(() -> checkoutService.requireCapturedPayment(PlatformEntityType.HOTEL, bookingId));
    }

    @Test
    void getCheckoutForBooking_rejectsOtherUser() {
        UUID owner = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        FinanceOrder order = FinanceOrder.builder()
                .orderNumber("ORD-1")
                .entityType(PlatformEntityType.HOTEL)
                .bookingId(bookingId)
                .userId(owner)
                .partnerId(UUID.randomUUID())
                .currency("INR")
                .subtotal(java.math.BigDecimal.TEN)
                .couponAmount(java.math.BigDecimal.ZERO)
                .platformFee(java.math.BigDecimal.ZERO)
                .taxAmount(java.math.BigDecimal.ZERO)
                .totalAmount(java.math.BigDecimal.TEN)
                .status(FinanceOrderStatus.PENDING)
                .build();
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(PlatformEntityType.HOTEL, bookingId))
                .thenReturn(Optional.of(order));

        BookingException ex = assertThrows(BookingException.class,
                () -> checkoutService.getCheckoutForBooking(PlatformEntityType.HOTEL, bookingId, attacker));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}
