package com.explorenext.booking.finance.wallet;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.dto.response.WalletResponse;
import com.explorenext.booking.finance.dto.response.WalletTransactionResponse;
import com.explorenext.booking.finance.entity.PartnerWallet;
import com.explorenext.booking.finance.entity.WalletTransaction;
import com.explorenext.booking.finance.enums.WalletTransactionType;
import com.explorenext.booking.finance.repository.PartnerWalletRepository;
import com.explorenext.booking.finance.repository.WalletTransactionRepository;
import com.explorenext.booking.dto.response.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WalletService {
    private final PartnerWalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;

    @Transactional
    public PartnerWallet getOrCreateWallet(UUID partnerId) {
        return walletRepository.findByPartnerIdAndDeletedFalse(partnerId)
                .orElseGet(() -> walletRepository.save(PartnerWallet.builder()
                        .partnerId(partnerId)
                        .currency("INR")
                        .build()));
    }

    @Transactional
    public void creditPending(UUID partnerId, BigDecimal amount, UUID orderId, String description) {
        PartnerWallet wallet = getOrCreateWallet(partnerId);
        wallet.setPendingBalance(wallet.getPendingBalance().add(amount));
        walletRepository.save(wallet);
        recordTx(wallet, partnerId, orderId, null, null, WalletTransactionType.CREDIT, amount, description);
    }

    @Transactional
    public void releaseToAvailable(UUID partnerId, BigDecimal amount, UUID settlementId) {
        PartnerWallet wallet = getOrCreateWallet(partnerId);
        if (wallet.getPendingBalance().compareTo(amount) < 0) {
            throw new BookingException("Insufficient pending balance", HttpStatus.BAD_REQUEST);
        }
        wallet.setPendingBalance(wallet.getPendingBalance().subtract(amount));
        wallet.setAvailableBalance(wallet.getAvailableBalance().add(amount));
        wallet.setWithdrawableBalance(wallet.getWithdrawableBalance().add(amount));
        walletRepository.save(wallet);
        recordTx(wallet, partnerId, null, settlementId, null, WalletTransactionType.SETTLEMENT, amount,
                "Settlement released to available balance");
    }

    /**
     * Claws back partner earnings after a refund. Prefers pending balance, then available/withdrawable.
     */
    @Transactional
    public void debitForRefund(UUID partnerId, BigDecimal amount, UUID orderId, String description) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        PartnerWallet wallet = getOrCreateWallet(partnerId);
        BigDecimal remaining = amount;

        BigDecimal fromPending = wallet.getPendingBalance().min(remaining);
        if (fromPending.compareTo(BigDecimal.ZERO) > 0) {
            wallet.setPendingBalance(wallet.getPendingBalance().subtract(fromPending));
            remaining = remaining.subtract(fromPending);
        }
        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal fromAvailable = wallet.getAvailableBalance().min(remaining);
            wallet.setAvailableBalance(wallet.getAvailableBalance().subtract(fromAvailable));
            wallet.setWithdrawableBalance(wallet.getWithdrawableBalance().min(wallet.getAvailableBalance()));
            // Keep withdrawable in sync when available drops below it
            if (wallet.getWithdrawableBalance().compareTo(wallet.getAvailableBalance()) > 0) {
                wallet.setWithdrawableBalance(wallet.getAvailableBalance());
            }
            remaining = remaining.subtract(fromAvailable);
        }
        walletRepository.save(wallet);
        recordTx(wallet, partnerId, orderId, null, null, WalletTransactionType.REFUND, amount,
                description != null ? description : "Refund clawback");
        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            // Ledger may go negative only in the transaction record; balances are floored at zero above.
            // Log for ops reconciliation when wallet had insufficient funds.
        }
    }

    @Transactional
    public void debitForPayout(UUID partnerId, BigDecimal amount, UUID payoutId) {
        if (transactionRepository.existsByPayoutIdAndTypeAndDeletedFalse(payoutId, WalletTransactionType.PAYOUT)) {
            return;
        }
        PartnerWallet wallet = getOrCreateWallet(partnerId);
        if (wallet.getWithdrawableBalance().compareTo(amount) < 0) {
            throw new BookingException("Insufficient withdrawable balance", HttpStatus.BAD_REQUEST);
        }
        wallet.setWithdrawableBalance(wallet.getWithdrawableBalance().subtract(amount));
        wallet.setAvailableBalance(wallet.getAvailableBalance().subtract(amount));
        walletRepository.save(wallet);
        recordTx(wallet, partnerId, null, null, payoutId, WalletTransactionType.PAYOUT, amount.negate(),
                "Payout debit");
    }

    /**
     * Restores withdrawable/available balances after a failed payout rail attempt.
     * Idempotent: no-op if debit never happened or adjustment already recorded.
     */
    @Transactional
    public void creditBackFailedPayout(UUID partnerId, BigDecimal amount, UUID payoutId) {
        if (!transactionRepository.existsByPayoutIdAndTypeAndDeletedFalse(payoutId, WalletTransactionType.PAYOUT)) {
            return;
        }
        if (transactionRepository.existsByPayoutIdAndTypeAndDeletedFalse(payoutId, WalletTransactionType.ADJUSTMENT)) {
            return;
        }
        PartnerWallet wallet = getOrCreateWallet(partnerId);
        wallet.setWithdrawableBalance(wallet.getWithdrawableBalance().add(amount));
        wallet.setAvailableBalance(wallet.getAvailableBalance().add(amount));
        walletRepository.save(wallet);
        recordTx(wallet, partnerId, null, null, payoutId, WalletTransactionType.ADJUSTMENT, amount,
                "Payout failure credit-back");
    }

    @Transactional(readOnly = true)
    public WalletResponse getBalance(UUID partnerId) {
        PartnerWallet wallet = getOrCreateWallet(partnerId);
        return toResponse(wallet);
    }

    @Transactional(readOnly = true)
    public PageResponse<WalletTransactionResponse> listTransactions(UUID partnerId, int page, int size) {
        return PageResponse.from(transactionRepository
                .findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(partnerId, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toTxResponse));
    }

    private void recordTx(PartnerWallet wallet, UUID partnerId, UUID orderId, UUID settlementId, UUID payoutId,
                          WalletTransactionType type, BigDecimal amount, String description) {
        transactionRepository.save(WalletTransaction.builder()
                .walletId(wallet.getId())
                .partnerId(partnerId)
                .orderId(orderId)
                .settlementId(settlementId)
                .payoutId(payoutId)
                .type(type)
                .amount(amount.abs())
                .currency(wallet.getCurrency())
                .balanceAfter(wallet.getWithdrawableBalance())
                .description(description)
                .build());
    }

    private WalletResponse toResponse(PartnerWallet w) {
        return WalletResponse.builder()
                .id(w.getId())
                .partnerId(w.getPartnerId())
                .currency(w.getCurrency())
                .pendingBalance(w.getPendingBalance())
                .availableBalance(w.getAvailableBalance())
                .withdrawableBalance(w.getWithdrawableBalance())
                .build();
    }

    private WalletTransactionResponse toTxResponse(WalletTransaction t) {
        return WalletTransactionResponse.builder()
                .id(t.getId())
                .walletId(t.getWalletId())
                .partnerId(t.getPartnerId())
                .orderId(t.getOrderId())
                .settlementId(t.getSettlementId())
                .payoutId(t.getPayoutId())
                .type(t.getType())
                .amount(t.getAmount())
                .currency(t.getCurrency())
                .balanceAfter(t.getBalanceAfter())
                .description(t.getDescription())
                .createdAt(t.getCreatedAt())
                .build();
    }
}
