package com.explorenext.booking.finance.payout;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.dto.request.PayoutRequestDto;
import com.explorenext.booking.finance.dto.response.PayoutResponse;
import com.explorenext.booking.finance.entity.FinancePayoutRequest;
import com.explorenext.booking.finance.entity.PartnerWallet;
import com.explorenext.booking.finance.enums.PayoutRequestStatus;
import com.explorenext.booking.finance.payout.spi.PayoutProvider;
import com.explorenext.booking.finance.payout.spi.PayoutProviderRegistry;
import com.explorenext.booking.finance.repository.FinancePayoutRequestRepository;
import com.explorenext.booking.finance.wallet.WalletService;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PayoutService {
    private final FinancePayoutRequestRepository payoutRepository;
    private final WalletService walletService;
    private final NotificationService notificationService;
    private final PayoutProviderRegistry payoutProviderRegistry;
    private final PartnerRepository partnerRepository;

    @Transactional
    public PayoutResponse requestPayout(UUID partnerId, PayoutRequestDto request) {
        payoutProviderRegistry.requireExecutable();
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
        FinancePayoutRequest saved = payoutRepository.save(payout);
        partnerRepository.findById(saved.getPartnerId()).ifPresent(partner ->
                notificationService.notifyPartner(partner.getUserId(), NotificationType.WITHDRAWAL_APPROVED,
                        "Withdrawal approved", "Your withdrawal of " + saved.getCurrency() + " " + saved.getAmount()
                                + " has been approved.", saved.getId()));
        return toResponse(saved);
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

    /**
     * Executes an approved payout against the configured rail.
     * <ul>
     *   <li>Never marks PAID unless the provider returns a confirmed PAID/SUCCESS status</li>
     *   <li>Idempotent: PAID returns as-is; PROCESSING with a provider id is not re-initiated</li>
     *   <li>Wallet debit is idempotent; failures credit the wallet back</li>
     * </ul>
     */
    @Transactional
    public PayoutResponse processPayout(UUID id) {
        FinancePayoutRequest payout = require(id);

        if (payout.getStatus() == PayoutRequestStatus.PAID) {
            return toResponse(payout);
        }

        if (payout.getStatus() == PayoutRequestStatus.PROCESSING
                && payout.getProviderPayoutId() != null
                && !payout.getProviderPayoutId().isBlank()) {
            // Uncertain / in-flight transfer — do not re-debit or invent a PAID outcome.
            log.info("Payout {} already PROCESSING with providerPayoutId present; skipping re-initiate", id);
            return toResponse(payout);
        }

        PayoutProvider rail = payoutProviderRegistry.requireExecutable();

        if (payout.getStatus() == PayoutRequestStatus.APPROVED) {
            String idempotencyKey = "payout-" + id;
            int claimed = payoutRepository.claimApprovedForProcessing(id, idempotencyKey, rail.providerId());
            if (claimed == 0) {
                return toResponse(require(id));
            }
            payout = require(id);
        } else if (payout.getStatus() != PayoutRequestStatus.PROCESSING) {
            throw new BookingException("Payout must be APPROVED", HttpStatus.BAD_REQUEST);
        }

        boolean debited = false;
        try {
            walletService.debitForPayout(payout.getPartnerId(), payout.getAmount(), payout.getId());
            debited = true;

            PayoutProvider.PayoutResult result = rail.initiatePayout(new PayoutProvider.PayoutRequest(
                    payout.getId(),
                    payout.getPartnerId(),
                    payout.getAmount(),
                    payout.getCurrency(),
                    null,
                    payout.getIdempotencyKey() != null ? payout.getIdempotencyKey() : "payout-" + id));

            applyProviderResult(payout, rail.providerId(), result);
            FinancePayoutRequest saved = payoutRepository.save(payout);

            if (saved.getStatus() == PayoutRequestStatus.FAILED && debited) {
                walletService.creditBackFailedPayout(saved.getPartnerId(), saved.getAmount(), saved.getId());
            }
            return toResponse(saved);
        } catch (BookingException ex) {
            markFailed(payout, safeFailureReason(ex));
            if (debited) {
                walletService.creditBackFailedPayout(payout.getPartnerId(), payout.getAmount(), payout.getId());
            }
            payoutRepository.save(payout);
            throw ex;
        } catch (RuntimeException ex) {
            log.error("Payout {} provider call failed: {}", id, ex.getMessage());
            markFailed(payout, "Provider error");
            if (debited) {
                walletService.creditBackFailedPayout(payout.getPartnerId(), payout.getAmount(), payout.getId());
            }
            payoutRepository.save(payout);
            throw new BookingException("Payout processing failed", HttpStatus.BAD_GATEWAY, "PAYOUT_PROVIDER_ERROR");
        }
    }

    private void applyProviderResult(FinancePayoutRequest payout, String providerId, PayoutProvider.PayoutResult result) {
        if (result == null) {
            markFailed(payout, "Empty provider response");
            return;
        }
        payout.setProvider(providerId);
        if (result.providerPayoutId() != null && !result.providerPayoutId().isBlank()) {
            payout.setProviderPayoutId(result.providerPayoutId());
        }
        if (result.bankReference() != null && !result.bankReference().isBlank()) {
            payout.setBankReference(result.bankReference());
        }

        String status = result.status() == null ? "" : result.status().trim().toUpperCase(Locale.ROOT);
        if ("PAID".equals(status) || "SUCCESS".equals(status) || "PROCESSED".equals(status)) {
            payout.setStatus(PayoutRequestStatus.PAID);
            payout.setProcessedAt(Instant.now());
            payout.setFailureReason(null);
            return;
        }
        if ("FAILED".equals(status) || "FAILURE".equals(status) || "CANCELLED".equals(status) || "CANCELED".equals(status)) {
            markFailed(payout, "Provider reported failure");
            return;
        }
        // PROCESSING / PENDING / unknown — keep PROCESSING; never invent PAID.
        payout.setStatus(PayoutRequestStatus.PROCESSING);
        log.warn("Payout {} left PROCESSING after provider status={}", payout.getId(), status);
    }

    private void markFailed(FinancePayoutRequest payout, String reason) {
        payout.setStatus(PayoutRequestStatus.FAILED);
        payout.setFailureReason(reason);
        payout.setProcessedAt(Instant.now());
    }

    private static String safeFailureReason(BookingException ex) {
        if ("PAYOUT_PROVIDER_UNAVAILABLE".equals(ex.getErrorCode())) {
            return "Payout provider unavailable";
        }
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return "Payout failed";
        }
        return message.length() > 500 ? message.substring(0, 500) : message;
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
