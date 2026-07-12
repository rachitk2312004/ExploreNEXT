package com.explorenext.booking.platform.repository;

import com.explorenext.booking.platform.entity.PlatformRefund;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.enums.RefundStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlatformRefundRepository extends JpaRepository<PlatformRefund, UUID> {
    Optional<PlatformRefund> findByIdAndDeletedFalse(UUID id);

    Page<PlatformRefund> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<PlatformRefund> findByStatusAndDeletedFalseOrderByCreatedAtDesc(RefundStatus status, Pageable pageable);

    boolean existsByEntityTypeAndBookingIdAndStatusInAndDeletedFalse(
            PlatformEntityType entityType, UUID bookingId, List<RefundStatus> statuses);

    boolean existsByEntityTypeAndBookingIdAndStatusInAndIdNotAndDeletedFalse(
            PlatformEntityType entityType, UUID bookingId, List<RefundStatus> statuses, UUID id);

    Optional<PlatformRefund> findByIdempotencyKeyAndDeletedFalse(String idempotencyKey);

    Optional<PlatformRefund> findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(
            PlatformEntityType entityType, UUID bookingId);

    Optional<PlatformRefund> findByProviderRefundIdAndDeletedFalse(String providerRefundId);

    List<PlatformRefund> findByFinancePaymentIdAndDeletedFalseOrderByCreatedAtDesc(UUID financePaymentId);

    List<PlatformRefund> findByStatusInAndDeletedFalseAndUpdatedAtBefore(
            List<RefundStatus> statuses, java.time.Instant updatedBefore);
}
