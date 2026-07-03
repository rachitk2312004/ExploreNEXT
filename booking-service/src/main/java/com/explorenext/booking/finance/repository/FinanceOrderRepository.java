package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.enums.FinanceOrderStatus;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface FinanceOrderRepository extends JpaRepository<FinanceOrder, UUID> {
    Optional<FinanceOrder> findByEntityTypeAndBookingIdAndDeletedFalse(
            PlatformEntityType entityType, UUID bookingId);

    Page<FinanceOrder> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<FinanceOrder> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId, Pageable pageable);

    Optional<FinanceOrder> findByIdAndDeletedFalse(UUID id);

    Page<FinanceOrder> findByStatusAndDeletedFalseOrderByCreatedAtDesc(
            FinanceOrderStatus status, Pageable pageable);

    long countByPartnerIdAndDeletedFalseAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            UUID partnerId, Instant from, Instant to);

    @Query("""
            SELECT COALESCE(SUM(o.taxAmount), 0) FROM FinanceOrder o
            WHERE o.deleted = false AND o.status = com.explorenext.booking.finance.enums.FinanceOrderStatus.PAID
            AND o.updatedAt >= :from AND o.updatedAt < :to
            """)
    BigDecimal sumTaxAmountBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            SELECT COALESCE(SUM(o.platformFee), 0) FROM FinanceOrder o
            WHERE o.deleted = false AND o.status = com.explorenext.booking.finance.enums.FinanceOrderStatus.PAID
            AND o.updatedAt >= :from AND o.updatedAt < :to
            """)
    BigDecimal sumPlatformFeeBetween(@Param("from") Instant from, @Param("to") Instant to);
}
