package com.explorenext.auth.subscription;

import com.explorenext.auth.enums.SubscriptionStatus;
import com.explorenext.auth.enums.SubscriptionType;

/**
 * Maps Razorpay subscription provider statuses to ExploreNEXT subscription state.
 *
 * <p>Entitlement rule: only {@link SubscriptionStatus#ACTIVE} and
 * {@link SubscriptionStatus#CANCEL_AT_PERIOD_END} (with a valid billing period) grant Premium.
 * {@link SubscriptionStatus#PAST_DUE} never grants Premium — failed payments revoke access immediately.
 *
 * <p>Unknown Razorpay statuses never grant Premium; they are logged and ignored for upgrades.
 */
public final class RazorpaySubscriptionStatusMapper {

    private RazorpaySubscriptionStatusMapper() {}

    public enum MappedState {
        ENTITLED_ACTIVE,
        ENTITLED_CANCEL_AT_PERIOD_END,
        PAST_DUE,
        REVOKED,
        CHECKOUT_PENDING,
        IGNORED
    }

    /**
     * created — subscription created, awaiting first payment. No Premium access.
     */
    public static MappedState map(String providerStatus, boolean cancelAtPeriodEnd) {
        if (providerStatus == null || providerStatus.isBlank()) {
            return MappedState.IGNORED;
        }
        return switch (providerStatus.toLowerCase()) {
            case "created" -> MappedState.CHECKOUT_PENDING;
            case "authenticated", "active" -> cancelAtPeriodEnd
                    ? MappedState.ENTITLED_CANCEL_AT_PERIOD_END
                    : MappedState.ENTITLED_ACTIVE;
            case "pending" -> MappedState.PAST_DUE;
            case "halted" -> MappedState.REVOKED;
            case "cancelled", "completed", "expired" -> MappedState.REVOKED;
            default -> MappedState.IGNORED;
        };
    }

    public static SubscriptionStatus toExploreNextStatus(MappedState mapped) {
        return switch (mapped) {
            case ENTITLED_ACTIVE -> SubscriptionStatus.ACTIVE;
            case ENTITLED_CANCEL_AT_PERIOD_END -> SubscriptionStatus.CANCEL_AT_PERIOD_END;
            case PAST_DUE -> SubscriptionStatus.PAST_DUE;
            case REVOKED -> SubscriptionStatus.EXPIRED;
            case CHECKOUT_PENDING -> SubscriptionStatus.PENDING;
            case IGNORED -> SubscriptionStatus.FREE;
        };
    }

    public static SubscriptionType toExploreNextType(MappedState mapped) {
        return switch (mapped) {
            case ENTITLED_ACTIVE, ENTITLED_CANCEL_AT_PERIOD_END, PAST_DUE -> SubscriptionType.PREMIUM;
            case REVOKED, CHECKOUT_PENDING, IGNORED -> SubscriptionType.FREE;
        };
    }

    /** Higher rank = more privileged; used to resolve same-period conflicts. */
    public static int privilegeRank(MappedState mapped) {
        return switch (mapped) {
            case ENTITLED_ACTIVE -> 40;
            case ENTITLED_CANCEL_AT_PERIOD_END -> 35;
            case PAST_DUE -> 20;
            case CHECKOUT_PENDING -> 10;
            case REVOKED -> 5;
            case IGNORED -> 0;
        };
    }

    public static boolean grantsPremium(MappedState mapped) {
        return mapped == MappedState.ENTITLED_ACTIVE || mapped == MappedState.ENTITLED_CANCEL_AT_PERIOD_END;
    }
}
