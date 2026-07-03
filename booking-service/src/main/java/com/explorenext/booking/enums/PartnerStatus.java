package com.explorenext.booking.enums;

public enum PartnerStatus {
    /** Application submitted, waiting for an admin to pick it up. */
    PENDING,
    /** An admin is actively reviewing the application. */
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    SUSPENDED
}
