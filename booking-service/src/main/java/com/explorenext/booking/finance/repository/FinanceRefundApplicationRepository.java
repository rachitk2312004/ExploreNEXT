package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.FinanceRefundApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FinanceRefundApplicationRepository extends JpaRepository<FinanceRefundApplication, UUID> {
    boolean existsByProviderRefundIdAndDeletedFalse(String providerRefundId);

    Optional<FinanceRefundApplication> findByProviderRefundIdAndDeletedFalse(String providerRefundId);
}
