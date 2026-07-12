package com.explorenext.place.exception;

import org.springframework.http.HttpStatus;

/** Shared Premium gate constants for place-service. */
public final class PremiumAccess {
    public static final String CODE = "PREMIUM_REQUIRED";
    public static final String MESSAGE = "This feature requires an ExploreNEXT Premium subscription.";

    private PremiumAccess() {
    }

    public static PlaceException required() {
        return new PlaceException(MESSAGE, HttpStatus.FORBIDDEN, CODE);
    }
}
