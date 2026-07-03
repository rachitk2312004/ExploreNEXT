package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.FinanceInvoice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FinanceInvoiceRepository extends JpaRepository<FinanceInvoice, UUID> {
    List<FinanceInvoice> findByOrderIdAndDeletedFalse(UUID orderId);

    Page<FinanceInvoice> findByUserIdAndDeletedFalseOrderByIssuedAtDesc(UUID userId, Pageable pageable);

    Page<FinanceInvoice> findByPartnerIdAndDeletedFalseOrderByIssuedAtDesc(UUID partnerId, Pageable pageable);

    Optional<FinanceInvoice> findByInvoiceNumberAndDeletedFalse(String invoiceNumber);

    Optional<FinanceInvoice> findByIdAndDeletedFalse(UUID id);

    @Query("""
            SELECT COUNT(i) FROM FinanceInvoice i
            WHERE i.deleted = false AND i.invoiceNumber LIKE CONCAT(:prefix, '%')
            """)
    long countByInvoiceNumberPrefix(@Param("prefix") String prefix);
}
