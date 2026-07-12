package com.explorenext.auth.subscription;

import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.SubscriptionStatus;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.repository.RoleRepository;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.UserRepository;
import com.explorenext.auth.entity.Role;
import com.explorenext.auth.entity.UserRole;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.notification.NotificationPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Single source of truth for Premium entitlement: {@link Subscription} row + role sync.
 *
 * <p>Webhook ordering strategy: provider snapshots are applied only when they represent
 * equal-or-newer billing state. The primary monotonic key is {@code currentPeriodEnd}
 * (Razorpay {@code current_end} epoch). When period ends tie, {@link RazorpaySubscriptionStatusMapper}
 * privilege rank resolves conflicts. Revocation statuses ({@code cancelled}, {@code completed},
 * {@code halted}, {@code expired}) always apply at the same period — stale activation events
 * cannot override a newer cancellation.
 *
 * <p>Payment failure rule: {@code payment.failed} and provider {@code pending}/{@code halted}
 * map to {@link SubscriptionStatus#PAST_DUE} or revocation. {@link SubscriptionStatus#PAST_DUE}
 * never grants Premium — access is revoked immediately until payment succeeds again.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionLifecycleService {

    private static final String PAYMENT_PROVIDER = "RAZORPAY";

    private final SubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final NotificationPublisher notificationPublisher;

    @Transactional(readOnly = true)
    public boolean isPremiumEntitled(Subscription subscription) {
        if (subscription == null || subscription.isDeleted()) {
            return false;
        }
        if (subscription.getType() != SubscriptionType.PREMIUM) {
            return false;
        }
        SubscriptionStatus status = subscription.getStatus();
        if (status != SubscriptionStatus.ACTIVE && status != SubscriptionStatus.CANCEL_AT_PERIOD_END) {
            return false;
        }
        Instant periodEnd = subscription.getCurrentPeriodEnd();
        if (periodEnd != null && !periodEnd.isAfter(Instant.now())) {
            return false;
        }
        return subscription.isActive();
    }

    @Transactional(readOnly = true)
    public boolean isUserPremiumEntitled(UUID userId) {
        return userRepository.findById(userId)
                .flatMap(u -> subscriptionRepository.findByUserAndDeletedFalse(u))
                .map(this::isPremiumEntitled)
                .orElse(false);
    }

    @Transactional
    public void activateFromVerifiedPayment(
            User user,
            Subscription subscription,
            String razorpaySubscriptionId,
            String razorpayPaymentId,
            String razorpayPlanId,
            Instant periodStart,
            Instant periodEnd,
            boolean cancelAtPeriodEnd,
            String providerStatus) {
        subscription.setType(SubscriptionType.PREMIUM);
        subscription.setActive(true);
        subscription.setStatus(cancelAtPeriodEnd ? SubscriptionStatus.CANCEL_AT_PERIOD_END : SubscriptionStatus.ACTIVE);
        subscription.setPaymentProvider(PAYMENT_PROVIDER);
        subscription.setExternalSubscriptionId(razorpaySubscriptionId);
        subscription.setPendingCheckoutSubscriptionId(null);
        subscription.setRazorpayPlanId(razorpayPlanId);
        subscription.setLastRazorpayPaymentId(razorpayPaymentId);
        subscription.setStartDate(subscription.getStartDate() != null ? subscription.getStartDate() : Instant.now());
        subscription.setCurrentPeriodStart(periodStart);
        subscription.setCurrentPeriodEnd(periodEnd);
        subscription.setExpiryDate(periodEnd);
        subscription.setCancelAtPeriodEnd(cancelAtPeriodEnd);
        subscription.setProviderStatus(providerStatus);
        subscription.setLastSyncedPeriodEnd(periodEnd);

        syncRoleForEntitlement(user, subscription);
        user.setSubscription(subscription);
        subscription.setUser(user);
        subscriptionRepository.save(subscription);
        userRepository.save(user);
        log.info("subscription_lifecycle=activated userId={} razorpaySubId={} periodEnd={}",
                user.getId(), maskId(razorpaySubscriptionId), periodEnd);
        publishSubscriptionEvent(user, subscription, "SUBSCRIPTION_ACTIVATED",
                "Premium activated", "Your ExploreNEXT Premium subscription is now active.");
    }

    /**
     * Applies a Razorpay provider snapshot when it is equal-or-newer than local state.
     *
     * @return true if snapshot was applied, false if ignored as stale
     */
    @Transactional
    public boolean applyProviderSnapshotIfNewer(
            User user,
            Subscription subscription,
            RazorpaySubscriptionGateway.RazorpaySubscriptionSnapshot snapshot) {
        if (!shouldApplySnapshot(subscription, snapshot)) {
            log.info("subscription_lifecycle=stale_snapshot_ignored userId={} razorpaySubId={} providerStatus={} periodEnd={}",
                    user.getId(), maskId(snapshot.subscriptionId()), snapshot.providerStatus(), snapshot.currentPeriodEnd());
            return false;
        }
        applyProviderSnapshot(user, subscription, snapshot);
        return true;
    }

    @Transactional
    public void applyProviderSnapshot(
            User user,
            Subscription subscription,
            RazorpaySubscriptionGateway.RazorpaySubscriptionSnapshot snapshot) {
        String providerStatus = snapshot.providerStatus() != null
                ? snapshot.providerStatus().toLowerCase()
                : "";
        RazorpaySubscriptionStatusMapper.MappedState mapped =
                RazorpaySubscriptionStatusMapper.map(providerStatus, snapshot.cancelAtPeriodEnd());

        subscription.setPaymentProvider(PAYMENT_PROVIDER);
        subscription.setExternalSubscriptionId(snapshot.subscriptionId());
        subscription.setProviderStatus(providerStatus);
        if (snapshot.currentPeriodStart() != null) {
            subscription.setCurrentPeriodStart(snapshot.currentPeriodStart());
        }
        if (snapshot.currentPeriodEnd() != null) {
            subscription.setCurrentPeriodEnd(snapshot.currentPeriodEnd());
            subscription.setExpiryDate(snapshot.currentPeriodEnd());
            subscription.setLastSyncedPeriodEnd(snapshot.currentPeriodEnd());
        }
        subscription.setCancelAtPeriodEnd(snapshot.cancelAtPeriodEnd());

        switch (mapped) {
            case ENTITLED_ACTIVE -> {
                subscription.setType(SubscriptionType.PREMIUM);
                subscription.setActive(true);
                subscription.setStatus(SubscriptionStatus.ACTIVE);
            }
            case ENTITLED_CANCEL_AT_PERIOD_END -> {
                subscription.setType(SubscriptionType.PREMIUM);
                subscription.setActive(true);
                subscription.setStatus(SubscriptionStatus.CANCEL_AT_PERIOD_END);
            }
            case PAST_DUE -> {
                subscription.setType(SubscriptionType.PREMIUM);
                subscription.setActive(false);
                subscription.setStatus(SubscriptionStatus.PAST_DUE);
            }
            case REVOKED -> {
                if (snapshot.cancelAtPeriodEnd() && isPeriodStillValid(subscription)) {
                    subscription.setType(SubscriptionType.PREMIUM);
                    subscription.setActive(true);
                    subscription.setStatus(SubscriptionStatus.CANCEL_AT_PERIOD_END);
                } else {
                    revokePremium(user, subscription);
                    return;
                }
            }
            case CHECKOUT_PENDING -> {
                subscription.setType(SubscriptionType.FREE);
                subscription.setActive(true);
                subscription.setStatus(SubscriptionStatus.PENDING);
            }
            case IGNORED -> {
                log.debug("subscription_lifecycle=ignored_provider_status userId={} status={}",
                        user.getId(), providerStatus);
                return;
            }
        }

        syncRoleForEntitlement(user, subscription);
        user.setSubscription(subscription);
        subscription.setUser(user);
        subscriptionRepository.save(subscription);
        userRepository.save(user);
        log.info("subscription_lifecycle=snapshot_applied userId={} exploreNextStatus={} providerStatus={} entitled={}",
                user.getId(), subscription.getStatus(), providerStatus, isPremiumEntitled(subscription));
        publishForStatus(user, subscription);
    }

    /**
     * Payment failure: immediate Premium revocation (PAST_DUE is never entitled).
     */
    @Transactional
    public void handlePaymentFailed(User user, Subscription subscription) {
        subscription.setType(SubscriptionType.PREMIUM);
        subscription.setActive(false);
        subscription.setStatus(SubscriptionStatus.PAST_DUE);
        subscription.setProviderStatus("payment_failed");
        syncRoleForEntitlement(user, subscription);
        user.setSubscription(subscription);
        subscription.setUser(user);
        subscriptionRepository.save(subscription);
        userRepository.save(user);
        log.warn("subscription_lifecycle=payment_failed userId={} razorpaySubId={}",
                user.getId(), maskId(subscription.getExternalSubscriptionId()));
        publishSubscriptionEvent(user, subscription, "SUBSCRIPTION_PAYMENT_FAILED",
                "Payment failed", "We couldn't process your Premium subscription payment.");
    }

    @Transactional
    public void scheduleCancellationAtPeriodEnd(User user, Subscription subscription) {
        if (subscription.getStatus() == SubscriptionStatus.CANCEL_AT_PERIOD_END && subscription.isCancelAtPeriodEnd()) {
            log.info("subscription_lifecycle=cancel_already_scheduled userId={}", user.getId());
            return;
        }
        subscription.setCancelAtPeriodEnd(true);
        subscription.setStatus(SubscriptionStatus.CANCEL_AT_PERIOD_END);
        syncRoleForEntitlement(user, subscription);
        user.setSubscription(subscription);
        subscription.setUser(user);
        subscriptionRepository.save(subscription);
        userRepository.save(user);
        log.info("subscription_lifecycle=cancellation_scheduled userId={} periodEnd={}",
                user.getId(), subscription.getCurrentPeriodEnd());
        publishSubscriptionEvent(user, subscription, "SUBSCRIPTION_CANCELLED",
                "Subscription cancelled",
                "Your Premium plan will end at the close of the current billing period.");
    }

    @Transactional
    public void revokePremium(User user, Subscription subscription) {
        subscription.setType(SubscriptionType.FREE);
        subscription.setActive(false);
        subscription.setStatus(SubscriptionStatus.EXPIRED);
        subscription.setCancelAtPeriodEnd(false);
        subscription.setPendingCheckoutSubscriptionId(null);
        downgradeUserRole(user);
        user.setSubscription(subscription);
        subscription.setUser(user);
        subscriptionRepository.save(subscription);
        userRepository.save(user);
        log.info("subscription_lifecycle=revoked userId={}", user.getId());
        publishSubscriptionEvent(user, subscription, "SUBSCRIPTION_EXPIRED",
                "Premium expired", "Your ExploreNEXT Premium subscription has ended.");
    }

    @Transactional
    public void expireEndedSubscriptions() {
        subscriptionRepository.findExpiredEntitlements(Instant.now()).forEach(sub -> {
            User user = sub.getUser();
            if (user != null) {
                revokePremium(user, sub);
                log.info("subscription_lifecycle=period_expired userId={}", user.getId());
            }
        });
    }

    @Transactional
    public void syncRoleForEntitlement(User user, Subscription subscription) {
        if (isPremiumEntitled(subscription)) {
            upgradeUserRole(user);
        } else {
            downgradeUserRole(user);
        }
    }

    @Transactional
    public void markCheckoutPending(Subscription subscription, String razorpaySubscriptionId, String planId) {
        subscription.setStatus(SubscriptionStatus.PENDING);
        subscription.setPendingCheckoutSubscriptionId(razorpaySubscriptionId);
        subscription.setPaymentProvider(PAYMENT_PROVIDER);
        subscription.setRazorpayPlanId(planId);
        subscription.setProviderStatus("created");
        subscriptionRepository.save(subscription);
        log.info("subscription_lifecycle=checkout_pending razorpaySubId={}", maskId(razorpaySubscriptionId));
    }

    /**
     * Returns true when the incoming snapshot should be applied.
     * See class-level javadoc for ordering rules.
     */
    boolean shouldApplySnapshot(
            Subscription subscription,
            RazorpaySubscriptionGateway.RazorpaySubscriptionSnapshot snapshot) {
        String providerStatus = snapshot.providerStatus() != null
                ? snapshot.providerStatus().toLowerCase()
                : "";
        RazorpaySubscriptionStatusMapper.MappedState incoming =
                RazorpaySubscriptionStatusMapper.map(providerStatus, snapshot.cancelAtPeriodEnd());

        Instant incomingEnd = snapshot.currentPeriodEnd();
        Instant localEnd = subscription.getLastSyncedPeriodEnd() != null
                ? subscription.getLastSyncedPeriodEnd()
                : subscription.getCurrentPeriodEnd();

        if (incomingEnd != null && localEnd != null) {
            int cmp = incomingEnd.compareTo(localEnd);
            if (cmp < 0) {
                return false;
            }
            if (cmp > 0) {
                return true;
            }
        } else if (incomingEnd != null && localEnd == null) {
            return true;
        }

        if (RazorpaySubscriptionStatusMapper.grantsPremium(incoming)) {
            String localProvider = subscription.getProviderStatus();
            if (localProvider != null) {
                RazorpaySubscriptionStatusMapper.MappedState localMapped =
                        RazorpaySubscriptionStatusMapper.map(localProvider, subscription.isCancelAtPeriodEnd());
                if (RazorpaySubscriptionStatusMapper.privilegeRank(incoming)
                        <= RazorpaySubscriptionStatusMapper.privilegeRank(localMapped)) {
                    return false;
                }
            }
            return true;
        }

        // Revocation / downgrade statuses always apply at same period (block stale activations).
        return incoming == RazorpaySubscriptionStatusMapper.MappedState.REVOKED
                || incoming == RazorpaySubscriptionStatusMapper.MappedState.PAST_DUE
                || incoming == RazorpaySubscriptionStatusMapper.MappedState.CHECKOUT_PENDING;
    }

    private boolean isPeriodStillValid(Subscription subscription) {
        Instant end = subscription.getCurrentPeriodEnd();
        return end != null && end.isAfter(Instant.now());
    }

    private void upgradeUserRole(User user) {
        boolean hasSubscribedRole = user.getUserRoles().stream()
                .anyMatch(ur -> ur.getRole().getName() == RoleName.SUBSCRIBED_USER);
        if (!hasSubscribedRole) {
            Role subscribedRole = roleRepository.findByNameAndDeletedFalse(RoleName.SUBSCRIBED_USER)
                    .orElseThrow();
            user.getUserRoles().add(UserRole.builder().user(user).role(subscribedRole).build());
            user.getUserRoles().removeIf(ur -> ur.getRole().getName() == RoleName.USER);
            log.info("subscription_lifecycle=role_granted userId={} role=SUBSCRIBED_USER", user.getId());
        }
    }

    private void downgradeUserRole(User user) {
        boolean hadSubscribed = user.getUserRoles().stream()
                .anyMatch(ur -> ur.getRole().getName() == RoleName.SUBSCRIBED_USER);
        boolean hasUserRole = user.getUserRoles().stream()
                .anyMatch(ur -> ur.getRole().getName() == RoleName.USER);
        user.getUserRoles().removeIf(ur -> ur.getRole().getName() == RoleName.SUBSCRIBED_USER);
        if (!hasUserRole) {
            Role userRole = roleRepository.findByNameAndDeletedFalse(RoleName.USER)
                    .orElseThrow();
            user.getUserRoles().add(UserRole.builder().user(user).role(userRole).build());
        }
        if (hadSubscribed) {
            log.info("subscription_lifecycle=role_revoked userId={} role=SUBSCRIBED_USER", user.getId());
        }
    }

    private void publishForStatus(User user, Subscription subscription) {
        SubscriptionStatus status = subscription.getStatus();
        if (status == SubscriptionStatus.ACTIVE) {
            publishSubscriptionEvent(user, subscription, "SUBSCRIPTION_ACTIVATED",
                    "Premium activated", "Your ExploreNEXT Premium subscription is now active.");
        } else if (status == SubscriptionStatus.CANCEL_AT_PERIOD_END) {
            publishSubscriptionEvent(user, subscription, "SUBSCRIPTION_CANCELLED",
                    "Subscription cancelled",
                    "Your Premium plan will end at the close of the current billing period.");
        } else if (status == SubscriptionStatus.PAST_DUE) {
            publishSubscriptionEvent(user, subscription, "SUBSCRIPTION_PAYMENT_FAILED",
                    "Payment failed", "We couldn't process your Premium subscription payment.");
        }
    }

    private void publishSubscriptionEvent(
            User user,
            Subscription subscription,
            String type,
            String title,
            String body) {
        if (user == null || user.getId() == null || subscription == null) {
            return;
        }
        Instant periodEnd = subscription.getCurrentPeriodEnd();
        long periodEpoch = periodEnd != null ? periodEnd.getEpochSecond() : 0L;
        UUID subId = subscription.getId();
        String subKey = subId != null ? subId.toString() : "unknown";
        String idempotencyKey = "auth:subscription:" + subKey + ":" + type + ":" + periodEpoch;
        notificationPublisher.publish(
                user.getId(),
                "SUBSCRIPTION",
                type,
                title,
                body,
                subKey,
                idempotencyKey);
    }

    private static String maskId(String id) {
        if (id == null || id.length() < 8) {
            return "****";
        }
        return id.substring(0, 4) + "****";
    }
}
