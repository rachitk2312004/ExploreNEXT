package com.explorenext.booking.platform.enums;

/**
 * Refund lifecycle for cancellation and admin-driven refunds.
 * Terminal success states are only {@link #REFUNDED} and {@link #PARTIALLY_REFUNDED}
 * (and legacy {@link #COMPLETED} after successful disbursement).
 */
public enum RefundStatus {
    /** Cancelled with no money to return (unpaid or non-refundable policy). */
    NOT_REQUIRED,
    /** Refund recorded; awaiting provider submission (legacy guest request). */
    PENDING,
    /** Submitted to provider; awaiting confirmation / webhook. */
    PROCESSING,
    /** Full refund confirmed by provider. */
    REFUNDED,
    /** Partial refund confirmed by provider. */
    PARTIALLY_REFUNDED,
    /** Provider or system failure; may be retried or moved to manual review. */
    FAILED,
    /** Needs human intervention. */
    MANUAL_REVIEW,
    /** Admin rejected a guest request. */
    REJECTED,
    /** Legacy guest request (maps to PENDING for new flows). */
    REQUESTED,
    /** Legacy admin approval before disbursement. */
    APPROVED,
    /** Legacy completed disbursement (treat as REFUNDED for display). */
    COMPLETED
}
