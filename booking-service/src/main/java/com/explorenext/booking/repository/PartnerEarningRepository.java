package com.explorenext.booking.repository;

import com.explorenext.booking.entity.PartnerEarning;
import com.explorenext.booking.enums.EarningStatus;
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

public interface PartnerEarningRepository extends JpaRepository<PartnerEarning, UUID> {
    Optional<PartnerEarning> findByBookingIdAndDeletedFalse(UUID bookingId);
    boolean existsByBookingIdAndDeletedFalse(UUID bookingId);

    Page<PartnerEarning> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(e.netAmount), 0) FROM PartnerEarning e WHERE e.deleted = false AND e.partner.id = :partnerId")
    BigDecimal sumNetByPartner(@Param("partnerId") UUID partnerId);

    @Query("SELECT COALESCE(SUM(e.netAmount), 0) FROM PartnerEarning e WHERE e.deleted = false AND e.partner.id = :partnerId AND e.status = :status")
    BigDecimal sumNetByPartnerAndStatus(@Param("partnerId") UUID partnerId, @Param("status") EarningStatus status);

    @Query("""
            SELECT COALESCE(SUM(e.netAmount), 0) FROM PartnerEarning e
            WHERE e.deleted = false AND e.partner.id = :partnerId
            AND e.createdAt BETWEEN :from AND :to
            """)
    BigDecimal sumNetByPartnerAndPeriod(@Param("partnerId") UUID partnerId,
                                        @Param("from") Instant from,
                                        @Param("to") Instant to);

    @Query(value = """
            SELECT TO_CHAR(created_at, 'YYYY-MM') as month, COALESCE(SUM(net_amount), 0)
            FROM partner_earnings
            WHERE deleted = false AND partner_id = :partnerId
            AND created_at >= :from
            GROUP BY TO_CHAR(created_at, 'YYYY-MM')
            ORDER BY month
            """, nativeQuery = true)
    List<Object[]> monthlyBreakdown(@Param("partnerId") UUID partnerId, @Param("from") Instant from);
}
