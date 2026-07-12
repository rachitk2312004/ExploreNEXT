package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.FinanceWebhookEvent;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FinanceWebhookEventRepository extends JpaRepository<FinanceWebhookEvent, UUID> {
    boolean existsByProviderAndEventIdAndDeletedFalse(PaymentProviderType provider, String eventId);

    Page<FinanceWebhookEvent> findByProcessedFalseAndDeletedFalseOrderByCreatedAtAsc(Pageable pageable);

    Page<FinanceWebhookEvent> findByDeletedFalseOrderByCreatedAtDesc(Pageable pageable);

    Page<FinanceWebhookEvent> findByProcessedAndDeletedFalseOrderByCreatedAtDesc(boolean processed, Pageable pageable);
}
