package com.explorenext.booking.platform.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.finance.spi.RefundResult;
import com.explorenext.booking.platform.entity.PlatformRefund;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.repository.PlatformRefundRepository;
import com.explorenext.booking.platform.spi.BookingCancellationRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Retries or escalates stale platform refunds stuck in PENDING/PROCESSING.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefundReconciliationService {
    private static final List<RefundStatus> STALE_STATUSES = List.of(
            RefundStatus.PENDING, RefundStatus.PROCESSING);

    private final PlatformRefundRepository refundRepository;
    private final FinancePaymentRepository paymentRepository;
    private final PaymentService paymentService;
    private final BookingCancellationRegistry cancellationRegistry;
    private final AppProperties props;

    @Transactional
    public int reconcileStale() {
        int staleMinutes = props.getRefund().getReconciliationStaleMinutes();
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(staleMinutes));
        List<PlatformRefund> stale = refundRepository.findByStatusInAndDeletedFalseAndUpdatedAtBefore(
                STALE_STATUSES, cutoff);

        int updated = 0;
        for (PlatformRefund refund : stale) {
            try {
                if (reconcileOne(refund)) {
                    updated++;
                }
            } catch (Exception ex) {
                log.warn("Refund reconciliation failed for {}: {}", refund.getId(), ex.getMessage());
                refund.setStatus(RefundStatus.MANUAL_REVIEW);
                refund.setFailureReason(truncate("Reconciliation error: " + ex.getMessage()));
                refund.setProcessedAt(Instant.now());
                refundRepository.save(refund);
                updated++;
            }
        }
        if (!stale.isEmpty()) {
            log.info("Refund reconciliation: scanned={} updated={}", stale.size(), updated);
        }
        return updated;
    }

    private boolean reconcileOne(PlatformRefund refund) {
        // Provider already assigned an id — await webhook / leave for ops correlate.
        if (refund.getProviderRefundId() != null && !refund.getProviderRefundId().isBlank()) {
            return false;
        }

        if (refund.getFinancePaymentId() == null) {
            refund.setStatus(RefundStatus.MANUAL_REVIEW);
            refund.setFailureReason("No finance payment linked for retry");
            refund.setProcessedAt(Instant.now());
            refundRepository.save(refund);
            return true;
        }

        FinancePayment payment = paymentRepository.findByIdAndDeletedFalse(refund.getFinancePaymentId())
                .orElse(null);
        if (payment == null || !isRefundable(payment)) {
            refund.setStatus(RefundStatus.MANUAL_REVIEW);
            refund.setFailureReason("Payment not refundable for retry");
            refund.setProcessedAt(Instant.now());
            refundRepository.save(refund);
            return true;
        }

        BigDecimal amount = refund.getApprovedAmount() != null
                ? refund.getApprovedAmount() : refund.getRequestedAmount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            refund.setStatus(RefundStatus.MANUAL_REVIEW);
            refund.setFailureReason("Invalid refund amount for retry");
            refund.setProcessedAt(Instant.now());
            refundRepository.save(refund);
            return true;
        }

        // Same stable key as the original attempt — never invent a new identity.
        if (refund.getIdempotencyKey() == null || refund.getIdempotencyKey().isBlank()) {
            refund.setStatus(RefundStatus.MANUAL_REVIEW);
            refund.setFailureReason("Missing stable idempotency key — reconciliation blocked");
            refund.setProcessedAt(Instant.now());
            refundRepository.save(refund);
            return true;
        }
        String idempotencyKey = refund.getIdempotencyKey();

        try {
            RefundResult result = paymentService.processRefundWithResult(
                    payment.getId(), amount, refund.getReason(), idempotencyKey, refund.getId());
            refund.setProviderRefundId(result.providerRefundId());
            refund.setProviderStatus(result.status());

            String status = result.status() == null ? "" : result.status().trim().toUpperCase(Locale.ROOT);
            BigDecimal paid = refund.getPaidAmount() != null ? refund.getPaidAmount() : BigDecimal.ZERO;
            if ("REFUNDED".equals(status) || "PROCESSED".equals(status) || "SUCCESS".equals(status)) {
                refund.setLedgerApplied(true);
                refund.setDisbursedAt(Instant.now());
                refund.setProcessedAt(Instant.now());
                refund.setStatus(amount.compareTo(paid) >= 0
                        ? RefundStatus.REFUNDED : RefundStatus.PARTIALLY_REFUNDED);
                if (refund.getStatus() == RefundStatus.REFUNDED) {
                    cancellationRegistry.require(refund.getEntityType()).markRefunded(refund.getBookingId());
                }
            } else if ("FAILED".equals(status) || "FAILURE".equals(status)) {
                refund.setStatus(RefundStatus.MANUAL_REVIEW);
                refund.setFailureReason("Provider reported failure on reconcile retry");
                refund.setProcessedAt(Instant.now());
            } else {
                // Still pending with provider id — leave PROCESSING for webhook.
                refund.setStatus(RefundStatus.PROCESSING);
            }
            refundRepository.save(refund);
            return true;
        } catch (BookingException ex) {
            refund.setStatus(RefundStatus.MANUAL_REVIEW);
            refund.setFailureReason(truncate(ex.getMessage()));
            refund.setProcessedAt(Instant.now());
            refundRepository.save(refund);
            return true;
        }
    }

    private static boolean isRefundable(FinancePayment payment) {
        if (payment.getStatus() != FinancePaymentStatus.CAPTURED
                && payment.getStatus() != FinancePaymentStatus.PARTIALLY_REFUNDED) {
            return false;
        }
        BigDecimal remaining = payment.getAmount().subtract(payment.getRefundedAmount());
        return remaining.compareTo(BigDecimal.ZERO) > 0;
    }

    private static String truncate(String message) {
        if (message == null || message.isBlank()) {
            return "Reconciliation failed";
        }
        return message.length() > 500 ? message.substring(0, 500) : message;
    }
}
