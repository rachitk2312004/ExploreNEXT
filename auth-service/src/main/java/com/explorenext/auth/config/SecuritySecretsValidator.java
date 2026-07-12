package com.explorenext.auth.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * Fails startup in production if security-critical secrets are missing, blank, default,
 * or too short. Internal APIs rely on {@code INTERNAL_SERVICE_KEY} rather than JWT.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SecuritySecretsValidator {

    private static final String DEFAULT_INTERNAL_KEY = "explorenext-internal-dev";
    private static final int MIN_JWT_SECRET_LENGTH = 32;
    private static final int MIN_INTERNAL_KEY_LENGTH = 32;
    private static final Set<String> INSECURE_KEYS = Set.of(
            DEFAULT_INTERNAL_KEY,
            "change-me",
            "changeme",
            "secret",
            "password",
            "test",
            "dev"
    );

    private final AppProperties appProperties;
    private final Environment environment;

    @PostConstruct
    void validate() {
        boolean prod = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (!prod) {
            return;
        }
        String internalKey = appProperties.getInternalServiceKey();
        if (!isStrongInternalKey(internalKey)) {
            throw new IllegalStateException(
                    "INTERNAL_SERVICE_KEY must be set to a strong, non-default value of at least "
                            + MIN_INTERNAL_KEY_LENGTH
                            + " characters in production "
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

    /** Exposed for tests — mirrors production acceptance rules. */
    static boolean isStrongInternalKey(String key) {
        if (key == null || key.isBlank()) {
            return false;
        }
        String trimmed = key.trim();
        if (trimmed.length() < MIN_INTERNAL_KEY_LENGTH) {
            return false;
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (INSECURE_KEYS.contains(lower) || DEFAULT_INTERNAL_KEY.equals(trimmed)) {
            return false;
        }
        return !lower.contains("explorenext-internal-dev");
    }
}
