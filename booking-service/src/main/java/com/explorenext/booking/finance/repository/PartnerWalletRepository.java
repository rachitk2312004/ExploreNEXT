package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.PartnerWallet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PartnerWalletRepository extends JpaRepository<PartnerWallet, UUID> {
    Optional<PartnerWallet> findByPartnerIdAndDeletedFalse(UUID partnerId);
}
