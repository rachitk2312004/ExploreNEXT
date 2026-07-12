package com.explorenext.auth.subscription;

import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.SubscriptionWebhookEvent;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.SubscriptionStatus;
import com.explorenext.auth.enums.WebhookProcessingState;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.SubscriptionWebhookEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionReconciliationService {

    private static final EnumSet<SubscriptionStatus> RECONCILE_STATUSES = EnumSet.of(
            SubscriptionStatus.ACTIVE,
            SubscriptionStatus.CANCEL_AT_PERIOD_END,
            SubscriptionStatus.PENDING,
            SubscriptionStatus.PAST_DUE
    );

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionWebhookEventRepository webhookEventRepository;
    private final RazorpaySubscriptionGateway razorpayGateway;
    private final SubscriptionLifecycleService lifecycleService;
    private final SubscriptionWebhookService webhookService;

    public record ReconciliationReport(int subscriptionsChecked, int subscriptionsUpdated, int failedWebhooksRetried) {}

    @Transactional
    public ReconciliationReport reconcile() {
        lifecycleService.expireEndedSubscriptions();

        int checked = 0;
        int updated = 0;
        List<Subscription> candidates = subscriptionRepository.findReconciliationCandidates(RECONCILE_STATUSES);
        for (Subscription subscription : candidates) {
            String externalId = subscription.getExternalSubscriptionId();
            if (externalId == null || externalId.isBlank()) {
                continue;
            }
            checked++;
            try {
                RazorpaySubscriptionGateway.RazorpaySubscriptionSnapshot snapshot =
                        razorpayGateway.fetchSubscription(externalId);
                User user = subscription.getUser();
                if (user != null && lifecycleService.applyProviderSnapshotIfNewer(user, subscription, snapshot)) {
                    updated++;
                }
            } catch (Exception ex) {
                log.warn("subscription_reconciliation=fetch_failed razorpaySubId={} error={}",
                        maskId(externalId), ex.getMessage());
            }
        }

        int retried = 0;
        List<SubscriptionWebhookEvent> failed = webhookEventRepository.findAll().stream()
                .filter(e -> !e.isDeleted())
                .filter(e -> e.getProcessingState() == WebhookProcessingState.FAILED)
                .limit(25)
                .toList();
        for (SubscriptionWebhookEvent event : failed) {
            webhookService.reprocessFailedEvent(event);
            retried++;
        }

        log.info("subscription_reconciliation=complete checked={} updated={} webhooksRetried={}",
                checked, updated, retried);
        return new ReconciliationReport(checked, updated, retried);
    }

    private static String maskId(String id) {
        if (id == null || id.length() < 8) {
            return "****";
        }
        return id.substring(0, 4) + "****";
    }
}
