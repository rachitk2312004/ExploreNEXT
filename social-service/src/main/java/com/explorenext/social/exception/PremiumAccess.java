package com.explorenext.social.exception;

import org.springframework.http.HttpStatus;

/** Shared Premium gate constants for social-service. */
public final class PremiumAccess {
    public static final String CODE = "PREMIUM_REQUIRED";
    public static final String MESSAGE = "This feature requires an ExploreNEXT Premium subscription.";

    private PremiumAccess() {
    }

    public static SocialException required() {
        return new SocialException(MESSAGE, HttpStatus.FORBIDDEN, CODE);
    }
}
