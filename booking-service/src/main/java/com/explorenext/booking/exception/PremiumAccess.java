package com.explorenext.booking.exception;

import org.springframework.http.HttpStatus;

/** Shared Premium gate constants for booking-service. */
public final class PremiumAccess {
    public static final String CODE = "PREMIUM_REQUIRED";
    public static final String MESSAGE = "This feature requires an ExploreNEXT Premium subscription.";

    private PremiumAccess() {
    }

    public static BookingException required() {
        return new BookingException(MESSAGE, HttpStatus.FORBIDDEN, CODE);
    }
}
