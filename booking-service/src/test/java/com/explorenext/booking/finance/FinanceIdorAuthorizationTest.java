package com.explorenext.booking.finance;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.entity.FinanceInvoice;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.enums.FinanceOrderStatus;
import com.explorenext.booking.finance.enums.InvoiceStatus;
import com.explorenext.booking.finance.invoice.InvoiceService;
import com.explorenext.booking.finance.order.OrderService;
import com.explorenext.booking.finance.repository.FinanceInvoiceRepository;
import com.explorenext.booking.finance.repository.FinanceOrderItemRepository;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.finance.spi.PaymentSourceRegistry;
import com.explorenext.booking.finance.spi.PaymentSourceResolver;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinanceIdorAuthorizationTest {

    @Mock PaymentSourceRegistry sourceRegistry;
    @Mock FinanceOrderRepository orderRepository;
    @Mock FinanceOrderItemRepository itemRepository;
    @Mock FinanceInvoiceRepository invoiceRepository;
    @Mock FinancePaymentRepository paymentRepository;
    @Mock NotificationService notificationService;

    @InjectMocks OrderService orderService;

    @Test
    void getOrderForUser_rejectsOtherUsersOrder() {
        UUID owner = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        FinanceOrder order = FinanceOrder.builder()
                .userId(owner)
                .entityType(PlatformEntityType.HOTEL)
                .bookingId(UUID.randomUUID())
                .orderNumber("ORD-1")
                .currency("INR")
                .subtotal(BigDecimal.TEN)
                .couponAmount(BigDecimal.ZERO)
                .platformFee(BigDecimal.ZERO)
                .taxAmount(BigDecimal.ZERO)
                .totalAmount(BigDecimal.TEN)
                .status(FinanceOrderStatus.PENDING)
                .build();
        order.setId(orderId);
        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));

        BookingException ex = assertThrows(BookingException.class,
                () -> orderService.getOrderForUser(orderId, attacker));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void createOrder_rejectsWhenQuoteBelongsToAnotherUser() {
        UUID owner = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        when(orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(PlatformEntityType.HOTEL, bookingId))
                .thenReturn(Optional.empty());
        when(sourceRegistry.quote(PlatformEntityType.HOTEL, bookingId))
                .thenReturn(new PaymentSourceResolver.OrderQuote(
                        bookingId, owner, UUID.randomUUID(), "INR", "Hotel", List.of(),
                        BigDecimal.TEN, null, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.TEN,
                        BigDecimal.valueOf(12)));

        BookingException ex = assertThrows(BookingException.class,
                () -> orderService.createOrder(PlatformEntityType.HOTEL, bookingId, attacker));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void getInvoiceForUser_rejectsOtherUsersInvoice() {
        InvoiceService invoiceService = new InvoiceService(
                invoiceRepository, orderRepository, paymentRepository, notificationService);
        UUID owner = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();
        UUID invoiceId = UUID.randomUUID();
        FinanceInvoice invoice = FinanceInvoice.builder()
                .userId(owner)
                .orderId(UUID.randomUUID())
                .invoiceNumber("INV-1")
                .currency("INR")
                .subtotal(BigDecimal.TEN)
                .couponAmount(BigDecimal.ZERO)
                .platformFee(BigDecimal.ZERO)
                .taxAmount(BigDecimal.ZERO)
                .totalAmount(BigDecimal.TEN)
                .status(InvoiceStatus.ISSUED)
                .pdfContent("<html/>")
                .build();
        invoice.setId(invoiceId);
        when(invoiceRepository.findByIdAndDeletedFalse(invoiceId)).thenReturn(Optional.of(invoice));

        BookingException ex = assertThrows(BookingException.class,
                () -> invoiceService.getInvoiceForUser(invoiceId, attacker));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void getOrderForUser_allowsOwner() {
        UUID owner = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        FinanceOrder order = FinanceOrder.builder()
                .userId(owner)
                .entityType(PlatformEntityType.HOTEL)
                .bookingId(UUID.randomUUID())
                .orderNumber("ORD-1")
                .currency("INR")
                .subtotal(BigDecimal.TEN)
                .couponAmount(BigDecimal.ZERO)
                .platformFee(BigDecimal.ZERO)
                .taxAmount(BigDecimal.ZERO)
                .totalAmount(BigDecimal.TEN)
                .status(FinanceOrderStatus.PENDING)
                .build();
        order.setId(orderId);
        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));
        when(itemRepository.findByOrderIdAndDeletedFalse(orderId)).thenReturn(List.of());

        assertDoesNotThrow(() -> orderService.getOrderForUser(orderId, owner));
    }
}
