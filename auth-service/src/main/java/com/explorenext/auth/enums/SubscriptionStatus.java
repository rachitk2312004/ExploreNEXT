package com.explorenext.auth.enums;

/** ExploreNEXT subscription lifecycle state (source of truth: subscriptions.status). */
public enum SubscriptionStatus {
    FREE,
    PENDING,
    ACTIVE,
    CANCEL_AT_PERIOD_END,
    PAST_DUE,
    CANCELLED,
    EXPIRED
}
