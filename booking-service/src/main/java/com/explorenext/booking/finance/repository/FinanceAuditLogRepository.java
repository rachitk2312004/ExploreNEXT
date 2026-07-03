package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.FinanceAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FinanceAuditLogRepository extends JpaRepository<FinanceAuditLog, UUID> {
    Page<FinanceAuditLog> findByEntityTypeAndEntityIdAndDeletedFalseOrderByCreatedAtDesc(
            String entityType, UUID entityId, Pageable pageable);

    Page<FinanceAuditLog> findByDeletedFalseOrderByCreatedAtDesc(Pageable pageable);
}
