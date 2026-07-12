package com.explorenext.booking.platform.enums;

/**
 * Which cancellation policy was applied when computing a refund amount.
 * Snapshotted at cancellation time; historical rows are never rewritten when config changes.
 */
public enum RefundPolicyType {
    /** Guest-initiated cancel — time-window penalties may apply. */
    GUEST_CANCELLATION,
    /** Partner/operator cancel where the guest is not at fault — full remaining captured amount. */
    PARTNER_COMPENSATION,
    /** Entire bus trip cancelled by operator — same compensation as partner. */
    TRIP_CANCELLATION,
    /** Unpaid / nothing to refund. */
    NOT_APPLICABLE
}
