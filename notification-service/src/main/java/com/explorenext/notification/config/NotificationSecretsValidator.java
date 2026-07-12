package com.explorenext.notification.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationSecretsValidator implements ApplicationRunner {
    private final AppProperties appProperties;
    private final Environment environment;

    @Override
    public void run(ApplicationArguments args) {
        boolean prod = java.util.Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (!prod) {
            return;
        }
        String jwt = appProperties.getJwt() != null ? appProperties.getJwt().getSecret() : null;
        if (jwt == null || jwt.isBlank() || jwt.contains("change-me") || jwt.contains("dev")) {
            throw new IllegalStateException("JWT_SECRET must be a strong non-default value in production");
        }
        String key = appProperties.getInternalServiceKey();
        if (key == null || key.isBlank() || "explorenext-internal-dev".equals(key) || key.trim().length() < 32) {
            throw new IllegalStateException(
                    "INTERNAL_SERVICE_KEY must be a non-default value of at least 32 characters in production");
        }
        if (!appProperties.isPushEnabled()) {
            log.warn("NOTIFICATION_PUSH_ENABLED=false — Expo push delivery is disabled");
        }
    }
}
