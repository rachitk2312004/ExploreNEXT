package com.explorenext.booking.finance.refund;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.spi.RefundResult;
import com.explorenext.booking.platform.entity.PlatformRefund;
import com.explorenext.booking.platform.repository.PlatformRefundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class FinanceRefundBridge {
    private final FinanceOrderRepository orderRepository;
    @Lazy
    private final PaymentService paymentService;
    private final PlatformRefundRepository refundRepository;

    @Transactional
    public RefundResult disburse(PlatformRefund refund) {
        FinanceOrder order = orderRepository
                .findByEntityTypeAndBookingIdAndDeletedFalse(refund.getEntityType(), refund.getBookingId())
                .orElseThrow(() -> new BookingException("Finance order not found for refund", HttpStatus.NOT_FOUND));

        FinancePayment payment = paymentService.findCapturedForOrder(order.getId());
        if (payment == null) {
            throw new BookingException("No captured payment found for refund", HttpStatus.BAD_REQUEST);
        }

        BigDecimal amount = refund.getApprovedAmount() != null ? refund.getApprovedAmount() : refund.getRequestedAmount();
        if (refund.getIdempotencyKey() == null || refund.getIdempotencyKey().isBlank()) {
            refund.setStatus(com.explorenext.booking.platform.enums.RefundStatus.MANUAL_REVIEW);
            refund.setFailureReason("Missing stable idempotency key — provider disbursement blocked");
            refundRepository.save(refund);
            throw new BookingException(
                    "Refund lacks a stable idempotency key and was moved to MANUAL_REVIEW",
                    HttpStatus.CONFLICT,
                    "REFUND_MANUAL_REVIEW");
        }
        String idempotencyKey = refund.getIdempotencyKey();
        RefundResult result = paymentService.processRefundWithResult(
                payment.getId(), amount, refund.getReason(), idempotencyKey, refund.getId());

        refund.setFinancePaymentId(payment.getId());
        refund.setProviderRefundId(result.providerRefundId());
        refund.setProviderStatus(result.status());
        if (result.providerRefundId() != null) {
            refund.setDisbursedAt(Instant.now());
        }
        refundRepository.save(refund);
        return result;
    }
}
