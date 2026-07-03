package com.explorenext.booking.finance.refund;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.settlement.SettlementService;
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
    private final SettlementService settlementService;
    private final PlatformRefundRepository refundRepository;

    @Transactional
    public void disburse(PlatformRefund refund) {
        FinanceOrder order = orderRepository
                .findByEntityTypeAndBookingIdAndDeletedFalse(refund.getEntityType(), refund.getBookingId())
                .orElseThrow(() -> new BookingException("Finance order not found for refund", HttpStatus.NOT_FOUND));

        FinancePayment payment = paymentService.findCapturedForOrder(order.getId());
        if (payment == null) {
            throw new BookingException("No captured payment found for refund", HttpStatus.BAD_REQUEST);
        }

        BigDecimal amount = refund.getApprovedAmount() != null ? refund.getApprovedAmount() : refund.getRequestedAmount();
        paymentService.processRefund(payment.getId(), amount, refund.getReason());

        refund.setFinancePaymentId(payment.getId());
        refund.setProviderRefundId("refund-" + payment.getId());
        refund.setDisbursedAt(Instant.now());
        refundRepository.save(refund);

        settlementService.reverseSettlement(order.getId());
    }
}
