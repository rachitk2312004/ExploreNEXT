package com.explorenext.booking.finance.reconciliation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentReconciliationScheduler {
    private final PaymentReconciliationService reconciliationService;

    /** Nightly at 02:15 server time. */
    @Scheduled(cron = "${app.payment.reconciliation-cron:0 15 2 * * *}")
    public void runNightly() {
        try {
            var report = reconciliationService.reconcileRecent();
            log.info("Nightly reconciliation complete: {}", report);
        } catch (Exception ex) {
            log.error("Nightly reconciliation failed: {}", ex.getMessage());
        }
    }
}
