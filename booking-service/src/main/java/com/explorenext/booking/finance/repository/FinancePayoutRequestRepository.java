package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.FinancePayoutRequest;
import com.explorenext.booking.finance.enums.PayoutRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FinancePayoutRequestRepository extends JpaRepository<FinancePayoutRequest, UUID> {
    Page<FinancePayoutRequest> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(
            UUID partnerId, Pageable pageable);

    Page<FinancePayoutRequest> findByStatusAndDeletedFalseOrderByCreatedAtDesc(
            PayoutRequestStatus status, Pageable pageable);

    Optional<FinancePayoutRequest> findByIdAndDeletedFalse(UUID id);
}
