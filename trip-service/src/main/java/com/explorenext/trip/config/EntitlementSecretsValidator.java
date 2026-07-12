package com.explorenext.trip.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Ensures production pods have a non-default internal key and an in-cluster auth URL
 * so Premium entitlement checks do not fail-closed incorrectly.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EntitlementSecretsValidator {

    private static final String DEFAULT_KEY = "explorenext-internal-dev";

    private final AppProperties appProperties;
    private final Environment environment;

    @PostConstruct
    public void validate() {
        boolean prod = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (!prod) {
            return;
        }
        String key = appProperties.getInternalServiceKey();
        if (key == null || key.isBlank() || DEFAULT_KEY.equals(key) || key.trim().length() < 32) {
            throw new IllegalStateException(
                    "INTERNAL_SERVICE_KEY must be a non-default value of at least 32 characters in production "
                            + "for Premium entitlement checks");
        }
        String baseUrl = appProperties.getAuthService().getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()
                || baseUrl.contains("localhost") || baseUrl.contains("127.0.0.1")) {
            throw new IllegalStateException(
                    "AUTH_SERVICE_BASE_URL must point at auth-service (not localhost) in production");
        }
        log.info("Premium entitlement wiring validated for trip-service");
    }
}
