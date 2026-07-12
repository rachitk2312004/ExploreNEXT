package com.explorenext.booking.platform.service;

import com.explorenext.booking.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RefundReconciliationScheduler {
    private final RefundReconciliationService reconciliationService;
    private final AppProperties props;

    @Scheduled(cron = "${app.refund.reconciliation-cron:0 */15 * * * *}")
    public void run() {
        if (!props.getRefund().isReconciliationEnabled()) {
            return;
        }
        try {
            int updated = reconciliationService.reconcileStale();
            if (updated > 0) {
                log.info("Refund reconciliation complete: updated={}", updated);
            }
        } catch (Exception ex) {
            log.error("Refund reconciliation failed: {}", ex.getMessage());
        }
    }
}
