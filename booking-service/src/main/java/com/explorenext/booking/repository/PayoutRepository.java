package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Payout;
import com.explorenext.booking.enums.PayoutStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.UUID;

public interface PayoutRepository extends JpaRepository<Payout, UUID> {
    Page<Payout> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payout p WHERE p.deleted = false AND p.partner.id = :partnerId AND p.status = :status")
    BigDecimal sumByPartnerAndStatus(@Param("partnerId") UUID partnerId, @Param("status") PayoutStatus status);
}
