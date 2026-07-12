package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.FinancePayoutRequest;
import com.explorenext.booking.finance.enums.PayoutRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface FinancePayoutRequestRepository extends JpaRepository<FinancePayoutRequest, UUID> {
    Page<FinancePayoutRequest> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(
            UUID partnerId, Pageable pageable);

    Page<FinancePayoutRequest> findByStatusAndDeletedFalseOrderByCreatedAtDesc(
            PayoutRequestStatus status, Pageable pageable);

    Optional<FinancePayoutRequest> findByIdAndDeletedFalse(UUID id);

    Optional<FinancePayoutRequest> findByIdempotencyKeyAndDeletedFalse(String idempotencyKey);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE FinancePayoutRequest p
            SET p.status = com.explorenext.booking.finance.enums.PayoutRequestStatus.PROCESSING,
                p.idempotencyKey = :idempotencyKey,
                p.provider = :provider
            WHERE p.id = :id
              AND p.status = com.explorenext.booking.finance.enums.PayoutRequestStatus.APPROVED
              AND p.deleted = false
            """)
    int claimApprovedForProcessing(
            @Param("id") UUID id,
            @Param("idempotencyKey") String idempotencyKey,
            @Param("provider") String provider);
}
