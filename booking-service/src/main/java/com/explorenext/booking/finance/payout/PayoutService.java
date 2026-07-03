package com.explorenext.booking.finance.payout;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.dto.request.PayoutRequestDto;
import com.explorenext.booking.finance.dto.response.PayoutResponse;
import com.explorenext.booking.finance.entity.FinancePayoutRequest;
import com.explorenext.booking.finance.entity.PartnerWallet;
import com.explorenext.booking.finance.enums.PayoutRequestStatus;
import com.explorenext.booking.finance.repository.FinancePayoutRequestRepository;
import com.explorenext.booking.finance.wallet.WalletService;
import com.explorenext.booking.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PayoutService {
    private final FinancePayoutRequestRepository payoutRepository;
    private final WalletService walletService;
    private final NotificationService notificationService;

    @Transactional
    public PayoutResponse requestPayout(UUID partnerId, PayoutRequestDto request) {
        PartnerWallet wallet = walletService.getOrCreateWallet(partnerId);
        if (wallet.getWithdrawableBalance().compareTo(request.getAmount()) < 0) {
            throw new BookingException("Insufficient withdrawable balance", HttpStatus.BAD_REQUEST);
        }
        FinancePayoutRequest payout = FinancePayoutRequest.builder()
                .partnerId(partnerId)
                .walletId(wallet.getId())
                .amount(request.getAmount())
                .currency(wallet.getCurrency())
                .status(PayoutRequestStatus.PENDING)
                .build();
        return toResponse(payoutRepository.save(payout));
    }

    @Transactional
    public PayoutResponse adminApprove(UUID id, UUID adminId) {
        FinancePayoutRequest payout = require(id);
        if (payout.getStatus() != PayoutRequestStatus.PENDING) {
            throw new BookingException("Payout must be PENDING", HttpStatus.BAD_REQUEST);
        }
        payout.setStatus(PayoutRequestStatus.APPROVED);
        payout.setApprovedBy(adminId);
        payout.setApprovedAt(Instant.now());
        payout = payoutRepository.save(payout);
        notificationService.notifyPartner(payout.getPartnerId(), NotificationType.WITHDRAWAL_APPROVED,
                "Withdrawal approved", "Your withdrawal of " + payout.getCurrency() + " " + payout.getAmount()
                        + " has been approved.", payout.getId());
        return toResponse(payout);
    }

    @Transactional
    public PayoutResponse adminReject(UUID id, String reason) {
        FinancePayoutRequest payout = require(id);
        if (payout.getStatus() != PayoutRequestStatus.PENDING) {
            throw new BookingException("Payout must be PENDING", HttpStatus.BAD_REQUEST);
        }
        payout.setStatus(PayoutRequestStatus.REJECTED);
        payout.setFailureReason(reason);
        return toResponse(payoutRepository.save(payout));
    }

    @Transactional
    public PayoutResponse processPayout(UUID id) {
        FinancePayoutRequest payout = require(id);
        if (payout.getStatus() != PayoutRequestStatus.APPROVED) {
            throw new BookingException("Payout must be APPROVED", HttpStatus.BAD_REQUEST);
        }
        payout.setStatus(PayoutRequestStatus.PROCESSING);
        payoutRepository.save(payout);

        walletService.debitForPayout(payout.getPartnerId(), payout.getAmount(), payout.getId());
        payout.setStatus(PayoutRequestStatus.PAID);
        payout.setBankReference("MOCK-BANK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payout.setProcessedAt(Instant.now());
        return toResponse(payoutRepository.save(payout));
    }

    @Transactional(readOnly = true)
    public PageResponse<PayoutResponse> listByPartner(UUID partnerId, int page, int size) {
        return PageResponse.from(payoutRepository
                .findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(partnerId, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public PageResponse<PayoutResponse> adminList(PayoutRequestStatus status, int page, int size) {
        PayoutRequestStatus s = status == null ? PayoutRequestStatus.PENDING : status;
        return PageResponse.from(payoutRepository
                .findByStatusAndDeletedFalseOrderByCreatedAtDesc(s, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    private FinancePayoutRequest require(UUID id) {
        return payoutRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Payout request not found", HttpStatus.NOT_FOUND));
    }

    private PayoutResponse toResponse(FinancePayoutRequest p) {
        return PayoutResponse.builder()
                .id(p.getId())
                .partnerId(p.getPartnerId())
                .walletId(p.getWalletId())
                .amount(p.getAmount())
                .currency(p.getCurrency())
                .status(p.getStatus())
                .bankReference(p.getBankReference())
                .approvedBy(p.getApprovedBy())
                .approvedAt(p.getApprovedAt())
                .processedAt(p.getProcessedAt())
                .failureReason(p.getFailureReason())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
