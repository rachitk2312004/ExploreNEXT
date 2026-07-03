package com.explorenext.booking.enums;

/** Lifecycle of an accommodation property (hotel / hostel / house). */
public enum PropertyStatus {
    /** Partner is still editing; not visible in search. */
    DRAFT,
    /** Submitted for admin moderation. */
    PENDING,
    /** Approved and visible in search. */
    APPROVED,
    /** Rejected by admin (see moderation note). */
    REJECTED,
    /** Temporarily removed from search by admin. */
    SUSPENDED
}
