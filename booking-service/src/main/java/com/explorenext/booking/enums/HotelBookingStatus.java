package com.explorenext.booking.enums;

/** Lifecycle of a hotel room booking. */
public enum HotelBookingStatus {
    /** Created, awaiting payment / partner confirmation; holds inventory. */
    PENDING,
    /** Confirmed; inventory committed. */
    CONFIRMED,
    /** Guest has arrived. */
    CHECKED_IN,
    /** Stay completed. */
    CHECKED_OUT,
    /** Cancelled by guest, partner, or admin; inventory restored. */
    CANCELLED,
    /** Cancelled and refunded. */
    REFUNDED,
    /** Pending hold elapsed without confirmation; inventory restored. */
    EXPIRED;

    public boolean isActiveHold() {
        return this == PENDING || this == CONFIRMED || this == CHECKED_IN;
    }

    public boolean isTerminated() {
        return this == CANCELLED || this == REFUNDED || this == EXPIRED || this == CHECKED_OUT;
    }
}
