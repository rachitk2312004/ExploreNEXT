package com.explorenext.auth.subscription;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.razorpay.reconciliation-enabled", havingValue = "true", matchIfMissing = true)
public class SubscriptionReconciliationScheduler {

    private final SubscriptionReconciliationService reconciliationService;

    /** Default: every 6 hours at minute 20. */
    @Scheduled(cron = "${app.razorpay.reconciliation-cron:0 20 */6 * * *}")
    public void runScheduled() {
        try {
            var report = reconciliationService.reconcile();
            log.info("subscription_reconciliation=scheduled_result checked={} updated={} webhooksRetried={}",
                    report.subscriptionsChecked(), report.subscriptionsUpdated(), report.failedWebhooksRetried());
        } catch (Exception ex) {
            log.error("subscription_reconciliation=scheduled_failed error={}", ex.getMessage());
        }
    }
}
