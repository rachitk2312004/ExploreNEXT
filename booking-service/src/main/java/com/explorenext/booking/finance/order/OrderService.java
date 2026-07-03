package com.explorenext.booking.finance.order;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.dto.response.OrderResponse;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.entity.FinanceOrderItem;
import com.explorenext.booking.finance.enums.FinanceOrderStatus;
import com.explorenext.booking.finance.repository.FinanceOrderItemRepository;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.spi.PaymentSourceRegistry;
import com.explorenext.booking.finance.spi.PaymentSourceResolver;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final PaymentSourceRegistry sourceRegistry;
    private final FinanceOrderRepository orderRepository;
    private final FinanceOrderItemRepository itemRepository;

    @Transactional
    public OrderResponse createOrder(PlatformEntityType type, UUID bookingId) {
        orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(type, bookingId).ifPresent(o -> {
            throw new BookingException("Order already exists for this booking", HttpStatus.CONFLICT);
        });

        PaymentSourceResolver.OrderQuote quote = sourceRegistry.quote(type, bookingId);
        FinanceOrder order = FinanceOrder.builder()
                .orderNumber(generateOrderNumber())
                .entityType(type)
                .bookingId(bookingId)
                .userId(quote.userId())
                .partnerId(quote.partnerId())
                .currency(quote.currency())
                .subtotal(quote.subtotal())
                .couponCode(quote.couponCode())
                .couponAmount(quote.couponAmount())
                .platformFee(quote.platformFee())
                .taxAmount(quote.taxAmount())
                .totalAmount(quote.totalAmount())
                .gstPercent(quote.gstPercent())
                .description(quote.description())
                .status(FinanceOrderStatus.PENDING)
                .build();
        order = orderRepository.save(order);

        for (PaymentSourceResolver.LineItem item : quote.items()) {
            itemRepository.save(FinanceOrderItem.builder()
                    .orderId(order.getId())
                    .label(item.label())
                    .quantity(item.quantity())
                    .unitPrice(item.unitPrice())
                    .amount(item.amount())
                    .itemType(item.itemType())
                    .build());
        }
        return toResponse(order, quote.items());
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID id) {
        FinanceOrder order = orderRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Order not found", HttpStatus.NOT_FOUND));
        List<FinanceOrderItem> items = itemRepository.findByOrderIdAndDeletedFalse(id);
        return toResponse(order, items.stream()
                .map(i -> new PaymentSourceResolver.LineItem(
                        i.getLabel(), i.getQuantity(), i.getUnitPrice(), i.getAmount(), i.getItemType()))
                .toList());
    }

    @Transactional(readOnly = true)
    public OrderResponse getByBooking(PlatformEntityType type, UUID bookingId) {
        FinanceOrder order = orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(type, bookingId)
                .orElseThrow(() -> new BookingException("Order not found", HttpStatus.NOT_FOUND));
        return getOrder(order.getId());
    }

    @Transactional
    public void markPaid(UUID orderId) {
        FinanceOrder order = orderRepository.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new BookingException("Order not found", HttpStatus.NOT_FOUND));
        if (order.getStatus() == FinanceOrderStatus.PAID) {
            return;
        }
        order.setStatus(FinanceOrderStatus.PAID);
        orderRepository.save(order);
    }

    private static String generateOrderNumber() {
        int suffix = ThreadLocalRandom.current().nextInt(1000, 10000);
        return "ORD-" + System.currentTimeMillis() + "-" + suffix;
    }

    private OrderResponse toResponse(FinanceOrder o, List<PaymentSourceResolver.LineItem> items) {
        return OrderResponse.builder()
                .id(o.getId())
                .orderNumber(o.getOrderNumber())
                .entityType(o.getEntityType())
                .bookingId(o.getBookingId())
                .userId(o.getUserId())
                .partnerId(o.getPartnerId())
                .currency(o.getCurrency())
                .subtotal(o.getSubtotal())
                .couponCode(o.getCouponCode())
                .couponAmount(o.getCouponAmount())
                .platformFee(o.getPlatformFee())
                .taxAmount(o.getTaxAmount())
                .totalAmount(o.getTotalAmount())
                .gstPercent(o.getGstPercent())
                .status(o.getStatus())
                .description(o.getDescription())
                .items(items.stream().map(i -> OrderResponse.OrderItemResponse.builder()
                        .label(i.label())
                        .quantity(i.quantity())
                        .unitPrice(i.unitPrice())
                        .amount(i.amount())
                        .itemType(i.itemType())
                        .build()).toList())
                .createdAt(o.getCreatedAt())
                .updatedAt(o.getUpdatedAt())
                .build();
    }
}
