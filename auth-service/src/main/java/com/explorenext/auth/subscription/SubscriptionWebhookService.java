package com.explorenext.auth.subscription;

import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.SubscriptionWebhookEvent;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.WebhookProcessingState;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.SubscriptionWebhookEventRepository;
import com.explorenext.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionWebhookService {

    private static final Set<String> HANDLED_EVENTS = Set.of(
            "subscription.activated",
            "subscription.authenticated",
            "subscription.charged",
            "subscription.pending",
            "subscription.halted",
            "subscription.cancelled",
            "subscription.completed",
            "subscription.updated",
            "payment.failed"
    );

    private final RazorpaySubscriptionGateway razorpayGateway;
    private final SubscriptionWebhookEventRepository webhookEventRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;
    private final SubscriptionLifecycleService lifecycleService;

    public enum HandleResult {
        ACCEPTED,
        INVALID_SIGNATURE,
        MALFORMED_PAYLOAD
    }

    /**
     * Processes a Razorpay webhook. Invalid signatures and malformed payloads fail with a
     * non-2xx result so Razorpay can retry; duplicates and business processing stay idempotent.
     */
    @Transactional
    public HandleResult handle(String payload, String signature) {
        boolean verified = razorpayGateway.verifyWebhookSignature(payload, signature);
        if (!verified) {
            log.warn("subscription_webhook=rejected reason=invalid_signature");
            return HandleResult.INVALID_SIGNATURE;
        }

        RazorpaySubscriptionGateway.ParsedWebhookEvent parsed;
        try {
            parsed = razorpayGateway.parseWebhook(payload);
        } catch (AuthException ex) {
            log.warn("subscription_webhook=rejected reason=malformed_payload");
            return HandleResult.MALFORMED_PAYLOAD;
        }

        if (parsed.eventId() == null || parsed.eventId().isBlank()) {
            log.warn("subscription_webhook=ignored reason=missing_event_id");
            return HandleResult.MALFORMED_PAYLOAD;
        }

        log.info("subscription_webhook=received eventId={} eventType={} razorpaySubId={}",
                parsed.eventId(), parsed.eventType(), maskId(parsed.subscriptionId()));

        if (!tryBeginProcessing(parsed, payload)) {
            return HandleResult.ACCEPTED;
        }

        SubscriptionWebhookEvent record = webhookEventRepository.findByEventIdAndDeletedFalse(parsed.eventId())
                .orElseThrow();

        try {
            if (parsed.eventType() != null && HANDLED_EVENTS.contains(parsed.eventType())) {
                processEvent(parsed);
            } else {
                log.debug("subscription_webhook=unhandled_event_type eventType={}", parsed.eventType());
            }
            record.setProcessingState(WebhookProcessingState.PROCESSED);
            record.setProcessed(true);
            record.setProcessingError(null);
            log.info("subscription_webhook=processed eventId={} eventType={}", parsed.eventId(), parsed.eventType());
        } catch (Exception ex) {
            String msg = ex.getMessage() != null
                    ? ex.getMessage().substring(0, Math.min(512, ex.getMessage().length()))
                    : "error";
            record.setProcessingState(WebhookProcessingState.FAILED);
            record.setProcessed(false);
            record.setProcessingError(msg);
            log.error("subscription_webhook=processing_failed eventId={} error={}", parsed.eventId(), msg);
        }
        webhookEventRepository.save(record);
        return HandleResult.ACCEPTED;
    }

    /**
     * Inserts or claims a webhook event for processing.
     *
     * @return false when the event is a duplicate already processed or currently processing
     */
    private boolean tryBeginProcessing(RazorpaySubscriptionGateway.ParsedWebhookEvent parsed, String payload) {
        Optional<SubscriptionWebhookEvent> existing =
                webhookEventRepository.findByEventIdAndDeletedFalse(parsed.eventId());

        if (existing.isPresent()) {
            WebhookProcessingState state = existing.get().getProcessingState();
            if (state == WebhookProcessingState.PROCESSED) {
                log.debug("subscription_webhook=duplicate eventId={} state=PROCESSED", parsed.eventId());
                return false;
            }
            if (state == WebhookProcessingState.PROCESSING) {
                log.debug("subscription_webhook=duplicate eventId={} state=PROCESSING", parsed.eventId());
                return false;
            }
            if (state == WebhookProcessingState.FAILED) {
                int claimed = webhookEventRepository.claimForProcessing(parsed.eventId());
                if (claimed == 0) {
                    log.debug("subscription_webhook=retry_claim_failed eventId={}", parsed.eventId());
                    return false;
                }
                log.info("subscription_webhook=retry eventId={}", parsed.eventId());
                return true;
            }
            return false;
        }

        try {
            SubscriptionWebhookEvent record = SubscriptionWebhookEvent.builder()
                    .eventId(parsed.eventId())
                    .eventType(parsed.eventType())
                    .razorpaySubscriptionId(parsed.subscriptionId())
                    .userId(parsed.userId())
                    .payload(payload)
                    .signatureVerified(true)
                    .processed(false)
                    .processingState(WebhookProcessingState.PROCESSING)
                    .build();
            webhookEventRepository.saveAndFlush(record);
            return true;
        } catch (DataIntegrityViolationException ex) {
            log.debug("subscription_webhook=concurrent_duplicate eventId={}", parsed.eventId());
            return false;
        }
    }

    private void processEvent(RazorpaySubscriptionGateway.ParsedWebhookEvent parsed) {
        if (parsed.subscriptionId() == null || parsed.subscriptionId().isBlank()) {
            return;
        }

        Optional<Subscription> byExternal = subscriptionRepository
                .findByExternalSubscriptionIdAndDeletedFalse(parsed.subscriptionId());
        Optional<Subscription> byPending = subscriptionRepository
                .findByPendingCheckoutSubscriptionIdAndDeletedFalse(parsed.subscriptionId());
        Subscription subscription = byExternal.or(() -> byPending).orElse(null);

        User user = null;
        if (subscription != null) {
            user = subscription.getUser();
        } else if (parsed.userId() != null) {
            user = userRepository.findByIdWithRoles(parsed.userId()).orElse(null);
            if (user != null) {
                subscription = subscriptionRepository.findByUserAndDeletedFalse(user).orElse(null);
            }
        }

        if (user == null || subscription == null) {
            log.warn("subscription_webhook=no_local_subscription razorpaySubId={}", maskId(parsed.subscriptionId()));
            return;
        }

        if (parsed.userId() != null && !parsed.userId().equals(user.getId())) {
            log.warn("subscription_webhook=user_mismatch razorpaySubId={}", maskId(parsed.subscriptionId()));
            return;
        }

        if ("payment.failed".equals(parsed.eventType())) {
            lifecycleService.handlePaymentFailed(user, subscription);
            return;
        }

        RazorpaySubscriptionGateway.RazorpaySubscriptionSnapshot snapshot =
                razorpayGateway.fetchSubscription(parsed.subscriptionId());
        lifecycleService.applyProviderSnapshotIfNewer(user, subscription, snapshot);
    }

    /**
     * Replays a previously verified webhook event that failed during business processing.
     */
    @Transactional
    public void reprocessFailedEvent(SubscriptionWebhookEvent event) {
        if (event.getProcessingState() != WebhookProcessingState.FAILED) {
            return;
        }
        int claimed = webhookEventRepository.claimForProcessing(event.getEventId());
        if (claimed == 0) {
            return;
        }
        RazorpaySubscriptionGateway.ParsedWebhookEvent parsed = razorpayGateway.parseWebhook(event.getPayload());
        try {
            if (parsed.eventType() != null && HANDLED_EVENTS.contains(parsed.eventType())) {
                processEvent(parsed);
            }
            event.setProcessingState(WebhookProcessingState.PROCESSED);
            event.setProcessed(true);
            event.setProcessingError(null);
            log.info("subscription_webhook=replay_success eventId={}", event.getEventId());
        } catch (Exception ex) {
            String msg = ex.getMessage() != null
                    ? ex.getMessage().substring(0, Math.min(512, ex.getMessage().length()))
                    : "error";
            event.setProcessingState(WebhookProcessingState.FAILED);
            event.setProcessed(false);
            event.setProcessingError(msg);
            log.error("subscription_webhook=replay_failed eventId={} error={}", event.getEventId(), msg);
        }
        webhookEventRepository.save(event);
    }

    private static String maskId(String id) {
        if (id == null || id.length() < 8) {
            return "****";
        }
        return id.substring(0, 4) + "****";
    }
}
