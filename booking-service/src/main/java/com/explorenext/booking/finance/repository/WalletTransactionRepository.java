package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.WalletTransaction;
import com.explorenext.booking.finance.enums.WalletTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, UUID> {
    Page<WalletTransaction> findByWalletIdAndDeletedFalseOrderByCreatedAtDesc(
            UUID walletId, Pageable pageable);

    Page<WalletTransaction> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(
            UUID partnerId, Pageable pageable);

    boolean existsByPayoutIdAndTypeAndDeletedFalse(UUID payoutId, WalletTransactionType type);
}
