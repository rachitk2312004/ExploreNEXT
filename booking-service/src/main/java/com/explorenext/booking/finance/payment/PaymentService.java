package com.explorenext.booking.finance.payment;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.dto.response.PaymentResponse;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.idempotency.IdempotencyService;
import com.explorenext.booking.finance.invoice.InvoiceService;
import com.explorenext.booking.finance.order.OrderService;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.finance.settlement.SettlementService;
import com.explorenext.booking.finance.spi.*;
import com.explorenext.booking.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final IdempotencyService idempotencyService;
    private final FinancePaymentRepository paymentRepository;
    private final FinanceOrderRepository orderRepository;
    private final PaymentProviderRegistry providerRegistry;
    private final OrderService orderService;
    private final SettlementService settlementService;
    private final InvoiceService invoiceService;
    private final NotificationService notificationService;

    @Transactional
    public PaymentResponse initiatePayment(UUID orderId, UUID userId, PaymentProviderType provider,
                                           String idempotencyKey, String paymentMethod) {
        Optional<UUID> existingId = idempotencyService.checkAndStore(idempotencyKey);
        if (existingId.isPresent()) {
            return getPayment(existingId.get());
        }

        FinanceOrder order = orderRepository.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new BookingException("Order not found", HttpStatus.NOT_FOUND));
        if (!order.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this order", HttpStatus.FORBIDDEN);
        }
        if (paymentRepository.existsByOrderIdAndStatusAndDeletedFalse(orderId, FinancePaymentStatus.CAPTURED)) {
            throw new BookingException("Order already has a captured payment", HttpStatus.CONFLICT);
        }

        PaymentProviderType gateway = provider != null ? provider : PaymentProviderType.MOCK;
        FinancePayment payment = FinancePayment.builder()
                .orderId(orderId)
                .userId(userId)
                .provider(gateway)
                .amount(order.getTotalAmount())
                .currency(order.getCurrency())
                .status(FinancePaymentStatus.PENDING)
                .paymentMethod(paymentMethod)
                .idempotencyKey(idempotencyKey)
                .build();
        payment = paymentRepository.save(payment);

        PaymentProvider gatewayProvider = providerRegistry.getByType(gateway);
        PaymentIntentRequest intentRequest = new PaymentIntentRequest(
                orderId, order.getTotalAmount(), order.getCurrency(), idempotencyKey,
                Map.of("orderNumber", order.getOrderNumber()));
        PaymentIntentResult intent = gatewayProvider.createPaymentIntent(intentRequest);

        payment.setProviderPaymentId(intent.providerPaymentId());
        payment.setProviderOrderId(intent.providerOrderId());
        payment.setStatus(FinancePaymentStatus.AUTHORIZED);
        payment.setAuthorizedAt(Instant.now());
        payment = paymentRepository.save(payment);

        gatewayProvider.capturePayment(intent.providerPaymentId(), order.getTotalAmount());
        payment.setStatus(FinancePaymentStatus.CAPTURED);
        payment.setCapturedAt(Instant.now());
        payment = paymentRepository.save(payment);

        orderService.markPaid(orderId);
        settlementService.scheduleFromPayment(payment);
        invoiceService.generateForOrder(orderId);
        notificationService.notify(userId, NotificationType.PAYMENT_RECEIVED, "Payment received",
                order.getCurrency() + " " + order.getTotalAmount() + " received for order " + order.getOrderNumber(),
                order.getBookingId());

        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(UUID id) {
        return toResponse(require(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> listByUser(UUID userId, int page, int size) {
        return PageResponse.from(paymentRepository
                .findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    @Transactional
    public PaymentResponse processRefund(UUID paymentId, BigDecimal amount, String reason) {
        FinancePayment payment = require(paymentId);
        if (payment.getStatus() != FinancePaymentStatus.CAPTURED
                && payment.getStatus() != FinancePaymentStatus.PARTIALLY_REFUNDED) {
            throw new BookingException("Payment is not refundable", HttpStatus.BAD_REQUEST);
        }
        BigDecimal refundable = payment.getAmount().subtract(payment.getRefundedAmount());
        if (amount.compareTo(refundable) > 0) {
            throw new BookingException("Refund amount exceeds refundable balance", HttpStatus.BAD_REQUEST);
        }

        PaymentProvider gateway = providerRegistry.getByType(payment.getProvider());
        RefundResult result = gateway.refundPayment(payment.getProviderPaymentId(), amount, reason);

        payment.setRefundedAmount(payment.getRefundedAmount().add(amount));
        if (payment.getRefundedAmount().compareTo(payment.getAmount()) >= 0) {
            payment.setStatus(FinancePaymentStatus.REFUNDED);
        } else {
            payment.setStatus(FinancePaymentStatus.PARTIALLY_REFUNDED);
        }
        payment = paymentRepository.save(payment);

        FinanceOrder order = orderRepository.findByIdAndDeletedFalse(payment.getOrderId()).orElse(null);
        if (order != null) {
            notificationService.notify(payment.getUserId(), NotificationType.REFUND_PROCESSED,
                    "Refund processed", order.getCurrency() + " " + amount + " refunded.", order.getBookingId());
        }
        return toResponse(payment);
    }

    public FinancePayment findCapturedForOrder(UUID orderId) {
        return paymentRepository.findByOrderIdAndDeletedFalse(orderId).stream()
                .filter(p -> p.getStatus() == FinancePaymentStatus.CAPTURED
                        || p.getStatus() == FinancePaymentStatus.PARTIALLY_REFUNDED)
                .findFirst()
                .orElse(null);
    }

    private FinancePayment require(UUID id) {
        return paymentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Payment not found", HttpStatus.NOT_FOUND));
    }

    private PaymentResponse toResponse(FinancePayment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .orderId(p.getOrderId())
                .userId(p.getUserId())
                .provider(p.getProvider())
                .providerPaymentId(p.getProviderPaymentId())
                .providerOrderId(p.getProviderOrderId())
                .amount(p.getAmount())
                .currency(p.getCurrency())
                .status(p.getStatus())
                .paymentMethod(p.getPaymentMethod())
                .refundedAmount(p.getRefundedAmount())
                .authorizedAt(p.getAuthorizedAt())
                .capturedAt(p.getCapturedAt())
                .failedAt(p.getFailedAt())
                .failureReason(p.getFailureReason())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
