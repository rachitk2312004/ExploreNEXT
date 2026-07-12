package com.explorenext.booking.finance.checkout;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.audit.FinanceAuditService;
import com.explorenext.booking.finance.dto.response.PaymentCheckoutDetails;
import com.explorenext.booking.finance.dto.response.PaymentResponse;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.enums.FinanceOrderStatus;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.order.OrderService;
import com.explorenext.booking.finance.payment.PaymentProviderSelector;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Unified checkout pipeline owned by booking services.
 * Booking create → FinanceOrder → FinancePayment intent → checkout details.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookingCheckoutService {
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final FinanceOrderRepository orderRepository;
    private final FinancePaymentRepository paymentRepository;
    private final FinanceAuditService auditService;
    private final AppProperties appProperties;
    private final PaymentProviderSelector paymentProviderSelector;

    @Transactional
    public PaymentCheckoutDetails startCheckout(PlatformEntityType entityType, UUID bookingId, UUID userId) {
        var orderResponse = orderService.createOrder(entityType, bookingId, userId);
        PaymentProviderType provider = resolveProvider();
        String idempotencyKey = "checkout-" + entityType.name() + "-" + bookingId;
        PaymentResponse payment = paymentService.initiatePayment(
                orderResponse.getId(), userId, provider, idempotencyKey, "CHECKOUT");

        Instant holdExpiresAt = Instant.now().plusSeconds(paymentHoldMinutes() * 60L);
        auditService.log(userId, "SYSTEM", "CHECKOUT_STARTED", "FinancePayment", payment.getId(),
                Map.of("entityType", entityType.name(), "bookingId", bookingId.toString(),
                        "provider", provider.name()));

        return PaymentCheckoutDetails.builder()
                .financeOrderId(orderResponse.getId())
                .orderNumber(orderResponse.getOrderNumber())
                .paymentId(payment.getId())
                .provider(payment.getProvider())
                .paymentStatus(payment.getStatus())
                .entityType(entityType)
                .bookingId(bookingId)
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .checkoutKey(payment.getCheckoutKey())
                .providerOrderId(payment.getProviderOrderId())
                .amountMinor(payment.getAmountMinor())
                .receipt(payment.getReceipt())
                .holdExpiresAt(holdExpiresAt)
                .build();
    }

    @Transactional(readOnly = true)
    public PaymentCheckoutDetails getCheckoutForBooking(PlatformEntityType entityType, UUID bookingId, UUID userId) {
        FinanceOrder order = orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(entityType, bookingId)
                .orElseThrow(() -> new BookingException("Finance order not found", HttpStatus.NOT_FOUND));
        if (!order.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this booking", HttpStatus.FORBIDDEN);
        }
        FinancePayment payment = paymentRepository.findByOrderIdAndDeletedFalse(order.getId()).stream()
                .findFirst()
                .orElseThrow(() -> new BookingException("Payment not found", HttpStatus.NOT_FOUND));
        PaymentResponse pr = paymentService.getPaymentForUser(payment.getId(), userId);
        return PaymentCheckoutDetails.builder()
                .financeOrderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .paymentId(payment.getId())
                .provider(payment.getProvider())
                .paymentStatus(payment.getStatus())
                .entityType(entityType)
                .bookingId(bookingId)
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .checkoutKey(pr.getCheckoutKey())
                .providerOrderId(payment.getProviderOrderId())
                .amountMinor(pr.getAmountMinor())
                .receipt(pr.getReceipt())
                .build();
    }

    /**
     * Partner confirmation must not bypass unpaid checkouts — payment capture is the source of truth.
     */
    @Transactional(readOnly = true)
    public void requireCapturedPayment(PlatformEntityType entityType, UUID bookingId) {
        FinanceOrder order = orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(entityType, bookingId)
                .orElseThrow(() -> new BookingException(
                        "No payment order for this booking", HttpStatus.BAD_REQUEST));
        boolean paid = paymentRepository.existsByOrderIdAndStatusAndDeletedFalse(
                order.getId(), FinancePaymentStatus.CAPTURED);
        if (!paid) {
            throw new BookingException(
                    "Cannot confirm booking before payment is captured", HttpStatus.CONFLICT);
        }
    }

    @Transactional
    public PaymentResponse verifyAndComplete(UUID paymentId, UUID userId,
                                             String providerOrderId, String providerPaymentId,
                                             String signature) {
        return paymentService.verifyCheckout(paymentId, userId, providerOrderId, providerPaymentId, signature);
    }

    @Transactional
    public PaymentResponse retryCheckout(UUID paymentId, UUID userId) {
        return paymentService.retryPayment(paymentId, userId);
    }

    @Transactional
    public void cancelCheckout(UUID paymentId, UUID userId) {
        paymentService.cancelPayment(paymentId, userId);
    }

    @Transactional
    public int expireStaleCheckouts() {
        Instant cutoff = Instant.now().minusSeconds(paymentHoldMinutes() * 60L);
        var pending = paymentRepository.findByStatusAndDeletedFalseOrderByCreatedAtDesc(
                FinancePaymentStatus.PENDING,
                org.springframework.data.domain.PageRequest.of(0, 200));
        int expired = 0;
        for (FinancePayment payment : pending) {
            if (payment.getCreatedAt() != null && payment.getCreatedAt().isBefore(cutoff)) {
                paymentService.markFailed(payment, "Payment checkout timed out");
                orderRepository.findByIdAndDeletedFalse(payment.getOrderId()).ifPresent(order -> {
                    if (order.getStatus() == FinanceOrderStatus.PENDING) {
                        order.setStatus(FinanceOrderStatus.CANCELLED);
                        orderRepository.save(order);
                    }
                });
                expired++;
            }
        }
        if (expired > 0) {
            log.info("Expired {} stale payment checkouts", expired);
        }
        return expired;
    }

    private PaymentProviderType resolveProvider() {
        return paymentProviderSelector.resolve(null);
    }

    private int paymentHoldMinutes() {
        Integer configured = appProperties.getPayment().getCheckoutTimeoutMinutes();
        return configured != null && configured > 0 ? configured : 15;
    }
}
