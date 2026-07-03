package com.explorenext.auth.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Fails startup in production if security-critical secrets are missing or still set to
 * their committed development defaults. This closes the "default INTERNAL_SERVICE_KEY +
 * permitAll internal endpoints" account-takeover risk (Phase 12 security finding C1).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SecuritySecretsValidator {

    private static final String DEFAULT_INTERNAL_KEY = "explorenext-internal-dev";
    private static final int MIN_JWT_SECRET_LENGTH = 32;

    private final AppProperties appProperties;
    private final Environment environment;

    @PostConstruct
    void validate() {
        boolean prod = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (!prod) {
            return;
        }
        String internalKey = appProperties.getInternalServiceKey();
        if (internalKey == null || internalKey.isBlank() || DEFAULT_INTERNAL_KEY.equals(internalKey)) {
            throw new IllegalStateException(
                    "INTERNAL_SERVICE_KEY must be set to a strong, non-default value in production "
                            + "(the internal API is not JWT-protected and relies on this key).");
        }
        String jwtSecret = appProperties.getJwt() != null ? appProperties.getJwt().getSecret() : null;
        if (jwtSecret == null || jwtSecret.length() < MIN_JWT_SECRET_LENGTH) {
            throw new IllegalStateException(
                    "JWT secret must be configured and at least " + MIN_JWT_SECRET_LENGTH
                            + " characters in production.");
        }
        log.info("Production security secrets validated: internal service key and JWT secret are set.");
    }
}
