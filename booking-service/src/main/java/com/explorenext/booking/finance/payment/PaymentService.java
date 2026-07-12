package com.explorenext.booking.finance.payment;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.audit.FinanceAuditService;
import com.explorenext.booking.finance.checkout.BookingPaymentBridge;
import com.explorenext.booking.finance.dto.response.PaymentResponse;
import com.explorenext.booking.finance.entity.FinanceOrder;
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
import com.explorenext.booking.finance.spi.*;
import com.explorenext.booking.platform.entity.PlatformRefund;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.repository.PlatformRefundRepository;
import com.explorenext.booking.service.NotificationService;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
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
    private final FinanceAuditService auditService;
    private final AppProperties appProperties;
    private final PaymentProviderSelector paymentProviderSelector;
    private final ObjectProvider<BookingPaymentBridge> bookingPaymentBridge;
    private final MeterRegistry meterRegistry;
    private final FinanceRefundApplicationRepository refundApplicationRepository;
    private final PlatformRefundRepository platformRefundRepository;

    @Transactional
    public PaymentResponse initiatePayment(UUID orderId, UUID userId, PaymentProviderType ignoredClientProvider,
                                           String idempotencyKey, String paymentMethod) {
        Optional<UUID> existingId = idempotencyService.checkAndStore(idempotencyKey);
        if (existingId.isPresent()) {
            return getPaymentForUser(existingId.get(), userId);
        }

        FinanceOrder order = orderRepository.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new BookingException("Order not found", HttpStatus.NOT_FOUND));
        if (!order.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this order", HttpStatus.FORBIDDEN);
        }
        if (paymentRepository.existsByOrderIdAndStatusAndDeletedFalse(orderId, FinancePaymentStatus.CAPTURED)) {
            throw new BookingException("Order already has a captured payment", HttpStatus.CONFLICT);
        }

        PaymentProviderType gateway = paymentProviderSelector.resolve(ignoredClientProvider);
        FinancePayment payment = FinancePayment.builder()
                .orderId(orderId)
                .userId(userId)
                .provider(gateway)
                .amount(order.getTotalAmount())
                .currency(order.getCurrency())
                .status(FinancePaymentStatus.PENDING)
                .paymentMethod(paymentMethod)
                .idempotencyKey(blankToNull(idempotencyKey))
                .build();
        try {
            payment = paymentRepository.save(payment);
        } catch (DataIntegrityViolationException ex) {
            // Concurrent create with same idempotency key — return the winner
            return idempotencyService.checkAndStore(idempotencyKey)
                    .map(id -> getPaymentForUser(id, userId))
                    .orElseThrow(() -> new BookingException("Duplicate payment request", HttpStatus.CONFLICT));
        }

        auditService.log(userId, "USER", "PAYMENT_CREATED", "FinancePayment", payment.getId(),
                Map.of("orderId", orderId.toString(), "provider", gateway.name(),
                        "amount", order.getTotalAmount().toPlainString()));

        PaymentProvider gatewayProvider = providerRegistry.getByType(gateway);
        PaymentIntentRequest intentRequest = new PaymentIntentRequest(
                orderId, order.getTotalAmount(), order.getCurrency(), idempotencyKey,
                Map.of("orderNumber", order.getOrderNumber(),
                        "financePaymentId", payment.getId().toString()));
        PaymentIntentResult intent = gatewayProvider.createPaymentIntent(intentRequest);

        payment.setProviderPaymentId(intent.providerPaymentId());
        payment.setProviderOrderId(intent.providerOrderId());

        if (intent.isImmediatelyCaptured()) {
            // Mock (and any sync provider): authorize + capture inline
            payment.setStatus(FinancePaymentStatus.AUTHORIZED);
            payment.setAuthorizedAt(Instant.now());
            payment = paymentRepository.save(payment);
            if (intent.providerPaymentId() != null) {
                gatewayProvider.capturePayment(intent.providerPaymentId(), order.getTotalAmount());
            }
            completeCapture(payment, intent.providerPaymentId(), paymentMethod);
            return toResponse(paymentRepository.findByIdAndDeletedFalse(payment.getId()).orElse(payment), intent);
        }

        // Async providers (Razorpay): return checkout params; capture via verify/webhook
        payment.setStatus(FinancePaymentStatus.PENDING);
        payment = paymentRepository.save(payment);
        auditService.log(userId, "USER", "PAYMENT_INTENT_CREATED", "FinancePayment", payment.getId(),
                Map.of("providerOrderId", String.valueOf(intent.providerOrderId())));
        return toResponse(payment, intent);
    }

    /**
     * Client-side checkout success callback. Never trusts the frontend alone —
     * verifies signature, then looks up the payment at the provider and validates amount/order.
     */
    @Transactional
    public PaymentResponse verifyCheckout(UUID paymentId, UUID userId,
                                          String providerOrderId, String providerPaymentId,
                                          String signature) {
        FinancePayment payment = require(paymentId);
        if (!payment.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this payment", HttpStatus.FORBIDDEN);
        }
        if (payment.getStatus() == FinancePaymentStatus.CAPTURED
                || payment.getStatus() == FinancePaymentStatus.PARTIALLY_REFUNDED
                || payment.getStatus() == FinancePaymentStatus.REFUNDED) {
            return toResponse(payment);
        }

        PaymentProvider gateway = providerRegistry.getByType(payment.getProvider());
        if (!gateway.verifyPaymentSignature(providerOrderId, providerPaymentId, signature)) {
            auditService.log(userId, "USER", "PAYMENT_SIGNATURE_INVALID", "FinancePayment", paymentId,
                    Map.of("providerOrderId", providerOrderId));
            throw new BookingException("Invalid payment signature", HttpStatus.UNAUTHORIZED);
        }

        if (payment.getProviderOrderId() != null
                && !payment.getProviderOrderId().equals(providerOrderId)) {
            throw new BookingException("Order id mismatch", HttpStatus.BAD_REQUEST);
        }

        PaymentLookupResult lookup = gateway.lookupPayment(providerPaymentId);
        validateLookup(payment, lookup, providerOrderId);

        String method = lookup.method() != null ? lookup.method() : payment.getPaymentMethod();
        if ("AUTHORIZED".equalsIgnoreCase(lookup.status())) {
            gateway.capturePayment(providerPaymentId, payment.getAmount());
        } else if (!"CAPTURED".equalsIgnoreCase(lookup.status())
                && !"PAID".equalsIgnoreCase(lookup.status())) {
            throw new BookingException("Payment not successful at provider (status=" + lookup.status() + ")",
                    HttpStatus.BAD_REQUEST);
        }

        completeCapture(payment, providerPaymentId, method);
        return toResponse(require(paymentId));
    }

    /**
     * Idempotent capture completion used by verify-checkout and webhooks.
     */
    @Transactional
    public FinancePayment completeCapture(FinancePayment payment, String providerPaymentId, String paymentMethod) {
        payment = paymentRepository.findByIdAndDeletedFalse(payment.getId())
                .orElseThrow(() -> new BookingException("Payment not found", HttpStatus.NOT_FOUND));

        if (payment.getStatus() == FinancePaymentStatus.CAPTURED
                || payment.getStatus() == FinancePaymentStatus.REFUNDED
                || payment.getStatus() == FinancePaymentStatus.PARTIALLY_REFUNDED) {
            return payment;
        }

        if (providerPaymentId != null) {
            payment.setProviderPaymentId(providerPaymentId);
        }
        if (paymentMethod != null) {
            payment.setPaymentMethod(paymentMethod);
        }
        if (payment.getAuthorizedAt() == null) {
            payment.setAuthorizedAt(Instant.now());
        }
        payment.setStatus(FinancePaymentStatus.CAPTURED);
        payment.setCapturedAt(Instant.now());
        payment.setFailureReason(null);
        payment = paymentRepository.save(payment);

        orderService.markPaid(payment.getOrderId());
        settlementService.scheduleFromPayment(payment);
        invoiceService.generateForOrder(payment.getOrderId());

        FinanceOrder order = orderRepository.findByIdAndDeletedFalse(payment.getOrderId()).orElse(null);
        if (order != null) {
            notificationService.notify(payment.getUserId(), NotificationType.PAYMENT_SUCCESS,
                    "Payment successful",
                    order.getCurrency() + " " + order.getTotalAmount() + " received for order "
                            + order.getOrderNumber(),
                    order.getBookingId());
            notificationService.notify(payment.getUserId(), NotificationType.PAYMENT_RECEIVED,
                    "Payment received",
                    order.getCurrency() + " " + order.getTotalAmount() + " received for order "
                            + order.getOrderNumber(),
                    order.getBookingId());
        }

        auditService.log(payment.getUserId(), "SYSTEM", "PAYMENT_CAPTURED", "FinancePayment", payment.getId(),
                Map.of("providerPaymentId", String.valueOf(payment.getProviderPaymentId()),
                        "providerOrderId", String.valueOf(payment.getProviderOrderId()),
                        "amount", payment.getAmount().toPlainString()));
        meterRegistry.counter("finance_payments_captured_total",
                "provider", payment.getProvider().name()).increment();
        final FinancePayment captured = payment;
        bookingPaymentBridge.ifAvailable(bridge -> bridge.onPaymentCaptured(captured));
        return payment;
    }

    @Transactional
    public FinancePayment markFailed(FinancePayment payment, String reason) {
        if (payment.getStatus() == FinancePaymentStatus.CAPTURED
                || payment.getStatus() == FinancePaymentStatus.REFUNDED) {
            return payment;
        }
        payment.setStatus(FinancePaymentStatus.FAILED);
        payment.setFailedAt(Instant.now());
        payment.setFailureReason(reason != null && reason.length() > 512 ? reason.substring(0, 512) : reason);
        payment = paymentRepository.save(payment);

        notificationService.notify(payment.getUserId(), NotificationType.PAYMENT_FAILED,
                "Payment failed",
                reason != null ? reason : "Your payment could not be completed.",
                payment.getOrderId());
        auditService.log(payment.getUserId(), "SYSTEM", "PAYMENT_FAILED", "FinancePayment", payment.getId(),
                Map.of("reason", String.valueOf(reason)));
        meterRegistry.counter("finance_payments_failed_total",
                "provider", payment.getProvider().name()).increment();
        FinancePayment failed = payment;
        bookingPaymentBridge.ifAvailable(bridge -> bridge.onPaymentFailedOrCancelled(failed, reason));
        return payment;
    }

    @Transactional
    public FinancePayment markCancelled(FinancePayment payment) {
        if (payment.getStatus() == FinancePaymentStatus.CAPTURED) {
            return payment;
        }
        payment.setStatus(FinancePaymentStatus.CANCELLED);
        payment.setFailedAt(Instant.now());
        payment = paymentRepository.save(payment);
        auditService.log(payment.getUserId(), "USER", "PAYMENT_CANCELLED", "FinancePayment", payment.getId(),
                Map.of());
        meterRegistry.counter("finance_payments_cancelled_total",
                "provider", payment.getProvider().name()).increment();
        FinancePayment cancelled = payment;
        bookingPaymentBridge.ifAvailable(bridge ->
                bridge.onPaymentFailedOrCancelled(cancelled, "Payment cancelled"));
        return payment;
    }

    @Transactional
    public PaymentResponse applyRefundFromWebhook(FinancePayment payment, BigDecimal amount,
                                                  String providerRefundId) {
        return toResponse(applyRefundLedger(payment, amount, providerRefundId, "WEBHOOK", null, true));
    }

    @Transactional
    public PaymentResponse processRefund(UUID paymentId, BigDecimal amount, String reason) {
        throw new BookingException(
                "Refunds require a stable platform idempotency key — use adminRetryRefund or cancellation path",
                HttpStatus.BAD_REQUEST,
                "REFUND_IDEMPOTENCY_REQUIRED");
    }

    /**
     * Admin retry of an existing platform refund. Always reuses the original idempotency key.
     * Legacy rows without a key are moved to {@link RefundStatus#MANUAL_REVIEW} and never
     * submitted to the provider.
     */
    @Transactional
    public PaymentResponse adminRetryRefund(UUID paymentId, BigDecimal amount, String reason) {
        FinancePayment payment = require(paymentId);
        var linked = platformRefundRepository.findByFinancePaymentIdAndDeletedFalseOrderByCreatedAtDesc(paymentId);
        PlatformRefund target = linked.stream()
                .filter(r -> r.getStatus() != RefundStatus.REJECTED
                        && r.getStatus() != RefundStatus.NOT_REQUIRED
                        && r.getStatus() != RefundStatus.REFUNDED
                        && r.getStatus() != RefundStatus.PARTIALLY_REFUNDED
                        && r.getStatus() != RefundStatus.COMPLETED)
                .findFirst()
                .orElse(null);
        if (target == null) {
            throw new BookingException(
                    "No retryable platform refund linked to this payment",
                    HttpStatus.BAD_REQUEST,
                    "REFUND_NOT_FOUND");
        }
        if (target.getIdempotencyKey() == null || target.getIdempotencyKey().isBlank()) {
            target.setStatus(RefundStatus.MANUAL_REVIEW);
            target.setFailureReason("Missing stable idempotency key — provider retry blocked");
            platformRefundRepository.save(target);
            throw new BookingException(
                    "Refund lacks a stable idempotency key and was moved to MANUAL_REVIEW",
                    HttpStatus.CONFLICT,
                    "REFUND_MANUAL_REVIEW");
        }
        if (amount == null) {
            amount = target.getApprovedAmount() != null ? target.getApprovedAmount() : target.getRequestedAmount();
        }
        String retryReason = reason != null && !reason.isBlank() ? reason : "Admin retry";
        target.setStatus(RefundStatus.PROCESSING);
        target.setFailureReason(null);
        platformRefundRepository.save(target);

        RefundResult result = processRefundWithResult(
                payment.getId(), amount, retryReason, target.getIdempotencyKey(), target.getId());
        return toResponse(require(paymentId), result.providerRefundId());
    }

    /**
     * Returns the provider refund id from the last refund call (stored via metadata when available).
     * Prefer reading from the RefundResult at the call site.
     */
    @Transactional
    public RefundResult processRefundWithResult(UUID paymentId, BigDecimal amount, String reason) {
        throw new BookingException(
                "Refunds require a stable platform idempotency key",
                HttpStatus.BAD_REQUEST,
                "REFUND_IDEMPOTENCY_REQUIRED");
    }

    @Transactional
    public RefundResult processRefundWithResult(UUID paymentId, BigDecimal amount, String reason,
                                                String idempotencyKey, UUID platformRefundId) {
        FinancePayment payment = require(paymentId);
        if (payment.getStatus() != FinancePaymentStatus.CAPTURED
                && payment.getStatus() != FinancePaymentStatus.PARTIALLY_REFUNDED) {
            throw new BookingException("Payment is not refundable", HttpStatus.BAD_REQUEST);
        }
        BigDecimal refundable = payment.getAmount().subtract(payment.getRefundedAmount());
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BookingException("Refund amount must be positive", HttpStatus.BAD_REQUEST);
        }
        if (amount.compareTo(refundable) > 0) {
            throw new BookingException("Refund amount exceeds refundable balance", HttpStatus.BAD_REQUEST);
        }
        if (payment.getProviderPaymentId() == null) {
            throw new BookingException("Payment has no provider payment id", HttpStatus.BAD_REQUEST);
        }
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BookingException(
                    "Refund idempotency key is required",
                    HttpStatus.BAD_REQUEST,
                    "REFUND_IDEMPOTENCY_REQUIRED");
        }

        PaymentProvider gateway = providerRegistry.getByType(payment.getProvider());
        RefundResult result = gateway.refundPayment(
                payment.getProviderPaymentId(), amount, reason, idempotencyKey);

        String providerStatus = result.status() == null ? "" : result.status().trim().toUpperCase();
        boolean confirmed = "REFUNDED".equals(providerStatus)
                || "PROCESSED".equals(providerStatus)
                || "SUCCESS".equals(providerStatus);

        if (confirmed) {
            applyRefundLedger(payment, result.amount() != null ? result.amount() : amount,
                    result.providerRefundId(), "API", platformRefundId, platformRefundId == null);
            auditService.log(payment.getUserId(), "SYSTEM", "PAYMENT_REFUND", "FinancePayment", payment.getId(),
                    Map.of("amount", amount.toPlainString(),
                            "providerRefundId", String.valueOf(result.providerRefundId())));
            return result;
        }

        if ("FAILED".equals(providerStatus) || "FAILURE".equals(providerStatus)) {
            throw new BookingException("Provider rejected refund", HttpStatus.BAD_GATEWAY, "REFUND_PROVIDER_FAILED");
        }

        // PROCESSING / PENDING / unknown — do not invent a successful ledger apply.
        auditService.log(payment.getUserId(), "SYSTEM", "PAYMENT_REFUND_PENDING", "FinancePayment", payment.getId(),
                Map.of("amount", amount.toPlainString(),
                        "providerRefundId", String.valueOf(result.providerRefundId()),
                        "providerStatus", providerStatus));
        return result;
    }

    /**
     * Applies refund amount to payment + settlement exactly once per providerRefundId.
     */
    @Transactional
    public FinancePayment applyRefundLedger(FinancePayment payment, BigDecimal amount, String providerRefundId,
                                            String source, UUID platformRefundId, boolean notify) {
        if (providerRefundId != null && !providerRefundId.isBlank()
                && refundApplicationRepository.existsByProviderRefundIdAndDeletedFalse(providerRefundId)) {
            return paymentRepository.findById(payment.getId()).orElse(payment);
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            amount = payment.getAmount().subtract(payment.getRefundedAmount());
        }
        BigDecimal refundable = payment.getAmount().subtract(payment.getRefundedAmount());
        BigDecimal applied = amount.min(refundable);
        if (applied.compareTo(BigDecimal.ZERO) <= 0) {
            return payment;
        }

        if (providerRefundId != null && !providerRefundId.isBlank()) {
            try {
                refundApplicationRepository.save(FinanceRefundApplication.builder()
                        .financePaymentId(payment.getId())
                        .providerRefundId(providerRefundId)
                        .amount(applied)
                        .source(source != null ? source : "UNKNOWN")
                        .platformRefundId(platformRefundId)
                        .build());
            } catch (DataIntegrityViolationException dup) {
                return paymentRepository.findById(payment.getId()).orElse(payment);
            }
        }

        payment.setRefundedAmount(payment.getRefundedAmount().add(applied));
        if (payment.getRefundedAmount().compareTo(payment.getAmount()) >= 0) {
            payment.setStatus(FinancePaymentStatus.REFUNDED);
            orderService.markRefunded(payment.getOrderId());
        } else {
            payment.setStatus(FinancePaymentStatus.PARTIALLY_REFUNDED);
        }
        payment = paymentRepository.save(payment);
        settlementService.reverseSettlement(payment.getOrderId(), applied);

        if (notify) {
            FinanceOrder order = orderRepository.findByIdAndDeletedFalse(payment.getOrderId()).orElse(null);
            UUID refId = order != null ? order.getBookingId() : payment.getOrderId();
            notificationService.notify(payment.getUserId(), NotificationType.REFUND_COMPLETED,
                    "Refund completed",
                    payment.getCurrency() + " " + applied + " refunded.",
                    refId);
        }
        auditService.log(payment.getUserId(), "SYSTEM", "PAYMENT_REFUNDED", "FinancePayment", payment.getId(),
                Map.of("amount", applied.toPlainString(),
                        "providerRefundId", String.valueOf(providerRefundId),
                        "source", String.valueOf(source)));
        return payment;
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(UUID id) {
        return toResponse(require(id));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentForUser(UUID id, UUID userId) {
        FinancePayment payment = require(id);
        if (!payment.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this payment", HttpStatus.FORBIDDEN);
        }
        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> listByUser(UUID userId, int page, int size) {
        return PageResponse.from(paymentRepository
                .findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> adminList(FinancePaymentStatus status, int page, int size) {
        var pageable = PageRequest.of(page, Math.min(size, 100));
        if (status == null) {
            return PageResponse.from(paymentRepository.findByDeletedFalseOrderByCreatedAtDesc(pageable)
                    .map(this::toResponse));
        }
        return PageResponse.from(paymentRepository
                .findByStatusAndDeletedFalseOrderByCreatedAtDesc(status, pageable)
                .map(this::toResponse));
    }

    public FinancePayment findCapturedForOrder(UUID orderId) {
        return paymentRepository.findByOrderIdAndDeletedFalse(orderId).stream()
                .filter(p -> p.getStatus() == FinancePaymentStatus.CAPTURED
                        || p.getStatus() == FinancePaymentStatus.PARTIALLY_REFUNDED)
                .findFirst()
                .orElse(null);
    }

    public FinancePayment findByProviderPaymentId(PaymentProviderType provider, String providerPaymentId) {
        return paymentRepository.findByProviderAndProviderPaymentIdAndDeletedFalse(provider, providerPaymentId)
                .orElse(null);
    }

    public FinancePayment findByProviderOrderId(PaymentProviderType provider, String providerOrderId) {
        return paymentRepository.findByProviderAndProviderOrderIdAndDeletedFalse(provider, providerOrderId)
                .orElse(null);
    }

    @Transactional
    public PaymentResponse cancelPayment(UUID paymentId, UUID userId) {
        FinancePayment payment = require(paymentId);
        if (!payment.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this payment", HttpStatus.FORBIDDEN);
        }
        return toResponse(markCancelled(payment));
    }

    @Transactional
    public PaymentResponse retryPayment(UUID paymentId, UUID userId) {
        FinancePayment payment = require(paymentId);
        if (!payment.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this payment", HttpStatus.FORBIDDEN);
        }
        if (payment.getStatus() != FinancePaymentStatus.FAILED
                && payment.getStatus() != FinancePaymentStatus.CANCELLED) {
            throw new BookingException("Only failed or cancelled payments can be retried", HttpStatus.BAD_REQUEST);
        }
        String newKey = "retry-" + paymentId + "-" + Instant.now().toEpochMilli();
        return initiatePayment(payment.getOrderId(), userId, null, newKey, payment.getPaymentMethod());
    }

    private void validateLookup(FinancePayment payment, PaymentLookupResult lookup, String providerOrderId) {
        if (lookup.providerOrderId() != null && providerOrderId != null
                && !lookup.providerOrderId().equals(providerOrderId)) {
            throw new BookingException("Provider order mismatch", HttpStatus.BAD_REQUEST);
        }
        if (lookup.amount() != null && payment.getAmount().compareTo(lookup.amount()) != 0) {
            throw new BookingException("Payment amount mismatch", HttpStatus.BAD_REQUEST);
        }
        if (lookup.currency() != null && payment.getCurrency() != null
                && !payment.getCurrency().equalsIgnoreCase(lookup.currency())) {
            throw new BookingException("Payment currency mismatch", HttpStatus.BAD_REQUEST);
        }
    }

    private FinancePayment require(UUID id) {
        return paymentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Payment not found", HttpStatus.NOT_FOUND));
    }

    private PaymentResponse toResponse(FinancePayment p) {
        return toResponse(p, (PaymentIntentResult) null);
    }

    private PaymentResponse toResponse(FinancePayment p, String providerRefundId) {
        PaymentResponse response = toResponse(p, (PaymentIntentResult) null);
        return response;
    }

    private PaymentResponse toResponse(FinancePayment p, PaymentIntentResult intent) {
        String checkoutKey = intent != null ? intent.checkoutKey() : null;
        if (checkoutKey == null && p.getProvider() == PaymentProviderType.RAZORPAY
                && p.getStatus() == FinancePaymentStatus.PENDING) {
            checkoutKey = appProperties.getPayment().getRazorpay().getKeyId();
        }
        String receipt = intent != null ? intent.receipt() : null;
        Long amountMinor = p.getAmount() == null ? null
                : p.getAmount().movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();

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
                .checkoutKey(blankToNull(checkoutKey))
                .receipt(receipt)
                .amountMinor(amountMinor)
                .build();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
