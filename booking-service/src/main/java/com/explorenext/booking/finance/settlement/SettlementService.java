package com.explorenext.booking.finance.settlement;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.dto.response.SettlementResponse;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.entity.FinanceSettlement;
import com.explorenext.booking.finance.enums.SettlementStatus;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.repository.FinanceSettlementRepository;
import com.explorenext.booking.finance.wallet.WalletService;
import com.explorenext.booking.finance.entity.FinanceOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class SettlementService {
    private final FinanceSettlementRepository settlementRepository;
    private final FinanceOrderRepository orderRepository;
    private final WalletService walletService;

    @Transactional
    public SettlementResponse scheduleFromPayment(FinancePayment payment) {
        FinanceOrder order = orderRepository.findByIdAndDeletedFalse(payment.getOrderId())
                .orElseThrow(() -> new BookingException("Order not found", HttpStatus.NOT_FOUND));

        BigDecimal platformFee = order.getPlatformFee() != null ? order.getPlatformFee() : BigDecimal.ZERO;
        // The platform fee IS the commission; both fields are persisted for reporting,
        // but the fee must be deducted from partner earnings exactly ONCE (it was
        // previously subtracted twice, systematically under-paying partners).
        BigDecimal commission = platformFee;
        BigDecimal gross = payment.getAmount();
        BigDecimal partnerEarnings = gross.subtract(platformFee);
        if (partnerEarnings.compareTo(BigDecimal.ZERO) < 0) {
            partnerEarnings = BigDecimal.ZERO;
        }

        FinanceSettlement settlement = FinanceSettlement.builder()
                .settlementNumber(generateSettlementNumber())
                .partnerId(order.getPartnerId())
                .orderId(order.getId())
                .paymentId(payment.getId())
                .currency(order.getCurrency())
                .grossAmount(gross)
                .platformFee(platformFee)
                .commissionAmount(commission)
                .taxAmount(order.getTaxAmount())
                .partnerEarnings(partnerEarnings)
                .status(SettlementStatus.PENDING)
                .build();
        settlement = settlementRepository.save(settlement);

        walletService.creditPending(order.getPartnerId(), partnerEarnings, order.getId(),
                "Pending earnings for order " + order.getOrderNumber());
        return toResponse(settlement);
    }

    @Transactional
    public SettlementResponse releaseSettlement(UUID settlementId) {
        FinanceSettlement settlement = require(settlementId);
        if (settlement.getStatus() != SettlementStatus.PENDING) {
            throw new BookingException("Settlement must be PENDING to release", HttpStatus.BAD_REQUEST);
        }
        settlement.setStatus(SettlementStatus.SCHEDULED);
        settlement.setScheduledAt(Instant.now());
        settlement = settlementRepository.save(settlement);

        walletService.releaseToAvailable(settlement.getPartnerId(), settlement.getPartnerEarnings(), settlement.getId());
        return toResponse(settlement);
    }

    @Transactional
    public SettlementResponse adminApprove(UUID settlementId) {
        FinanceSettlement settlement = require(settlementId);
        if (settlement.getStatus() == SettlementStatus.PENDING) {
            return releaseSettlement(settlementId);
        }
        if (settlement.getStatus() != SettlementStatus.SCHEDULED) {
            throw new BookingException("Settlement cannot be approved in status " + settlement.getStatus(),
                    HttpStatus.BAD_REQUEST);
        }
        return toResponse(settlement);
    }

    @Transactional
    public SettlementResponse hold(UUID settlementId, String reason) {
        FinanceSettlement settlement = require(settlementId);
        settlement.setStatus(SettlementStatus.HOLD);
        settlement.setHoldReason(reason);
        return toResponse(settlementRepository.save(settlement));
    }

    @Transactional
    public SettlementResponse markPaid(UUID settlementId) {
        FinanceSettlement settlement = require(settlementId);
        settlement.setStatus(SettlementStatus.PAID);
        settlement.setPaidAt(Instant.now());
        return toResponse(settlementRepository.save(settlement));
    }

    @Transactional(readOnly = true)
    public PageResponse<SettlementResponse> listByPartner(UUID partnerId, int page, int size) {
        return PageResponse.from(settlementRepository
                .findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(partnerId, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public PageResponse<SettlementResponse> adminList(SettlementStatus status, int page, int size) {
        SettlementStatus s = status == null ? SettlementStatus.PENDING : status;
        return PageResponse.from(settlementRepository
                .findByStatusAndDeletedFalseOrderByCreatedAtDesc(s, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    @Transactional
    public void reverseSettlement(UUID orderId) {
        settlementRepository.findByOrderIdAndDeletedFalse(orderId).forEach(s -> {
            if (s.getStatus() == SettlementStatus.PENDING || s.getStatus() == SettlementStatus.SCHEDULED) {
                s.setStatus(SettlementStatus.FAILED);
                s.setHoldReason("Reversed due to refund");
                settlementRepository.save(s);
            }
        });
    }

    private FinanceSettlement require(UUID id) {
        return settlementRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Settlement not found", HttpStatus.NOT_FOUND));
    }

    private static String generateSettlementNumber() {
        int suffix = ThreadLocalRandom.current().nextInt(1000, 10000);
        return "SET-" + System.currentTimeMillis() + "-" + suffix;
    }

    private SettlementResponse toResponse(FinanceSettlement s) {
        return SettlementResponse.builder()
                .id(s.getId())
                .settlementNumber(s.getSettlementNumber())
                .partnerId(s.getPartnerId())
                .orderId(s.getOrderId())
                .paymentId(s.getPaymentId())
                .currency(s.getCurrency())
                .grossAmount(s.getGrossAmount())
                .platformFee(s.getPlatformFee())
                .commissionAmount(s.getCommissionAmount())
                .taxAmount(s.getTaxAmount())
                .partnerEarnings(s.getPartnerEarnings())
                .status(s.getStatus())
                .scheduledAt(s.getScheduledAt())
                .paidAt(s.getPaidAt())
                .holdReason(s.getHoldReason())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
