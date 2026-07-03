package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.FinanceSettlement;
import com.explorenext.booking.finance.enums.SettlementStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FinanceSettlementRepository extends JpaRepository<FinanceSettlement, UUID> {
    List<FinanceSettlement> findByOrderIdAndDeletedFalse(UUID orderId);

    Page<FinanceSettlement> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(
            UUID partnerId, Pageable pageable);

    Page<FinanceSettlement> findByStatusAndDeletedFalseOrderByCreatedAtDesc(
            SettlementStatus status, Pageable pageable);

    Optional<FinanceSettlement> findByIdAndDeletedFalse(UUID id);

    @Query("""
            SELECT COALESCE(SUM(s.partnerEarnings), 0) FROM FinanceSettlement s
            WHERE s.deleted = false AND s.status = com.explorenext.booking.finance.enums.SettlementStatus.PAID
            AND s.paidAt >= :from AND s.paidAt < :to
            """)
    BigDecimal sumPaidEarningsBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            SELECT COALESCE(SUM(s.partnerEarnings), 0) FROM FinanceSettlement s
            WHERE s.deleted = false AND s.partnerId = :partnerId
            AND s.status = com.explorenext.booking.finance.enums.SettlementStatus.PAID
            AND s.paidAt >= :from AND s.paidAt < :to
            """)
    BigDecimal sumPaidEarningsForPartnerBetween(
            @Param("partnerId") UUID partnerId, @Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            SELECT COALESCE(SUM(s.partnerEarnings), 0) FROM FinanceSettlement s
            WHERE s.deleted = false AND s.partnerId = :partnerId
            AND s.status IN (com.explorenext.booking.finance.enums.SettlementStatus.PENDING,
                             com.explorenext.booking.finance.enums.SettlementStatus.SCHEDULED)
            """)
    BigDecimal sumPendingEarningsForPartner(@Param("partnerId") UUID partnerId);

    @Query("""
            SELECT COALESCE(SUM(s.platformFee), 0) FROM FinanceSettlement s
            WHERE s.deleted = false AND s.partnerId = :partnerId
            AND s.createdAt >= :from AND s.createdAt < :to
            """)
    BigDecimal sumPlatformFeeForPartnerBetween(
            @Param("partnerId") UUID partnerId, @Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            SELECT COALESCE(SUM(s.grossAmount), 0) FROM FinanceSettlement s
            WHERE s.deleted = false AND s.partnerId = :partnerId
            AND s.createdAt >= :from AND s.createdAt < :to
            """)
    BigDecimal sumGrossForPartnerBetween(
            @Param("partnerId") UUID partnerId, @Param("from") Instant from, @Param("to") Instant to);
}
