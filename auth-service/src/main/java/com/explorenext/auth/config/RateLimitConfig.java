package com.explorenext.auth.config;

import org.springframework.context.annotation.Configuration;

/**
 * Rate limiting readiness — integrate Bucket4j or Redis-based limiter here
 * for production (e.g. per-IP login throttling).
 */
@Configuration
public class RateLimitConfig {
}
