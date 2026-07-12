package com.explorenext.auth.config;

import org.springframework.context.annotation.Configuration;

/**
 * Redis-backed distributed rate limiting for auth abuse surfaces.
 * <p>
 * Implementation: {@link com.explorenext.auth.ratelimit.RateLimitFilter} +
 * {@link com.explorenext.auth.ratelimit.RateLimitService}.
 * Configuration: {@code app.rate-limit.*} and {@code app.trusted-proxy.*}.
 */
@Configuration
public class RateLimitConfig {
}
