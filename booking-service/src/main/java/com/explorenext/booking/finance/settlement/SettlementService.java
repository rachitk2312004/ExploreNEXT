package com.explorenext.booking.finance.settlement;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.dto.response.SettlementResponse;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.entity.FinanceSettlement;
import com.explorenext.booking.finance.enums.SettlementStatus;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.repository.FinanceSettlementRepository;
import com.explorenext.booking.finance.audit.FinanceAuditService;
import com.explorenext.booking.finance.wallet.WalletService;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class SettlementService {
    private final FinanceSettlementRepository settlementRepository;
    private final FinanceOrderRepository orderRepository;
    private final WalletService walletService;
    private final FinanceAuditService auditService;
    private final NotificationService notificationService;
    private final PartnerRepository partnerRepository;

    @Transactional
    public SettlementResponse scheduleFromPayment(FinancePayment payment) {
        // Idempotent: never create a second settlement for the same order/payment
        var existing = settlementRepository.findByOrderIdAndDeletedFalse(payment.getOrderId());
        if (!existing.isEmpty()) {
            return toResponse(existing.getFirst());
        }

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
        FinanceSettlement saved = settlementRepository.save(settlement);
        final String settlementNumber = saved.getSettlementNumber();
        final String orderNumber = order.getOrderNumber();
        final UUID bookingId = order.getBookingId();
        final UUID partnerId = order.getPartnerId();

        walletService.creditPending(partnerId, partnerEarnings, order.getId(),
                "Pending earnings for order " + orderNumber);
        auditService.log(order.getUserId(), "SYSTEM", "SETTLEMENT_CREATED", "FinanceSettlement",
                saved.getId(), Map.of(
                        "orderId", order.getId().toString(),
                        "partnerEarnings", partnerEarnings.toPlainString()));
        // Notify the partner account (wallet owner), not the guest who paid.
        partnerRepository.findById(partnerId).ifPresentOrElse(
                partner -> notificationService.notifyPartner(
                        partner.getUserId(),
                        NotificationType.SETTLEMENT_COMPLETED,
                        "Settlement scheduled",
                        "Settlement " + settlementNumber + " created for order " + orderNumber,
                        bookingId),
                () -> log.warn("Settlement created but partner {} not found for notify", partnerId));
        return toResponse(saved);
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
        reverseSettlement(orderId, null);
    }

    /**
     * Marks settlements failed and claws back partner wallet balances for the refunded amount.
     * When {@code refundAmount} is null, the full partner earnings are clawed back.
     */
    @Transactional
    public void reverseSettlement(UUID orderId, BigDecimal refundAmount) {
        settlementRepository.findByOrderIdAndDeletedFalse(orderId).forEach(s -> {
            if (s.getStatus() == SettlementStatus.FAILED) {
                return;
            }
            boolean partial = refundAmount != null
                    && s.getGrossAmount() != null
                    && s.getGrossAmount().compareTo(BigDecimal.ZERO) > 0
                    && refundAmount.compareTo(s.getGrossAmount()) < 0;

            BigDecimal clawback = s.getPartnerEarnings();
            if (partial) {
                clawback = s.getPartnerEarnings()
                        .multiply(refundAmount)
                        .divide(s.getGrossAmount(), 2, java.math.RoundingMode.HALF_UP);
            } else if (refundAmount != null) {
                clawback = refundAmount.min(s.getPartnerEarnings());
            }

            walletService.debitForRefund(s.getPartnerId(), clawback, orderId,
                    "Refund clawback for settlement " + s.getSettlementNumber());

            if (!partial) {
                s.setStatus(SettlementStatus.FAILED);
                s.setHoldReason("Reversed due to refund");
            } else {
                s.setHoldReason("Partial refund " + refundAmount);
            }
            settlementRepository.save(s);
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
