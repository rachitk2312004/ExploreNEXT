package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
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

public interface FinancePaymentRepository extends JpaRepository<FinancePayment, UUID> {
    List<FinancePayment> findByOrderIdAndDeletedFalse(UUID orderId);

    boolean existsByOrderIdAndStatusAndDeletedFalse(UUID orderId, FinancePaymentStatus status);

    Optional<FinancePayment> findByIdempotencyKeyAndDeletedFalse(String idempotencyKey);

    Optional<FinancePayment> findByProviderAndProviderPaymentIdAndDeletedFalse(
            PaymentProviderType provider, String providerPaymentId);

    Optional<FinancePayment> findByProviderAndProviderOrderIdAndDeletedFalse(
            PaymentProviderType provider, String providerOrderId);

    Optional<FinancePayment> findByIdAndDeletedFalse(UUID id);

    Page<FinancePayment> findByStatusAndDeletedFalseOrderByCreatedAtDesc(
            FinancePaymentStatus status, Pageable pageable);

    Page<FinancePayment> findByDeletedFalseOrderByCreatedAtDesc(Pageable pageable);

    Page<FinancePayment> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0) FROM FinancePayment p
            WHERE p.deleted = false AND p.status = com.explorenext.booking.finance.enums.FinancePaymentStatus.CAPTURED
            AND p.capturedAt >= :from AND p.capturedAt < :to
            """)
    BigDecimal sumCapturedAmountBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            SELECT COALESCE(SUM(p.refundedAmount), 0) FROM FinancePayment p
            WHERE p.deleted = false AND p.updatedAt >= :from AND p.updatedAt < :to
            AND p.refundedAmount > 0
            """)
    BigDecimal sumRefundedAmountBetween(@Param("from") Instant from, @Param("to") Instant to);

    long countByDeletedFalseAndStatusAndCapturedAtGreaterThanEqualAndCapturedAtLessThan(
            FinancePaymentStatus status, Instant from, Instant to);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0) FROM FinancePayment p
            WHERE p.deleted = false AND p.userId = :userId
            AND p.status = com.explorenext.booking.finance.enums.FinancePaymentStatus.CAPTURED
            AND p.capturedAt >= :from AND p.capturedAt < :to
            """)
    BigDecimal sumCapturedAmountForUserBetween(@Param("userId") UUID userId,
                                               @Param("from") Instant from,
                                               @Param("to") Instant to);

    long countByUserIdAndDeletedFalseAndStatusAndCapturedAtGreaterThanEqualAndCapturedAtLessThan(
            UUID userId, FinancePaymentStatus status, Instant from, Instant to);
}
