package com.explorenext.trip.exception;

import org.springframework.http.HttpStatus;

/** Shared Premium gate constants for trip-service. */
public final class PremiumAccess {
    public static final String CODE = "PREMIUM_REQUIRED";
    public static final String MESSAGE = "This feature requires an ExploreNEXT Premium subscription.";

    private PremiumAccess() {
    }

    public static TripException required() {
        return new TripException(MESSAGE, HttpStatus.FORBIDDEN, CODE);
    }
}
