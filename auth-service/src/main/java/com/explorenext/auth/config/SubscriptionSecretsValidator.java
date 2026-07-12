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
 * Fails production startup when Premium subscription billing Razorpay secrets are missing
 * or insecure. Independent of booking-service payment Razorpay validation.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionSecretsValidator {

    private static final Set<String> INSECURE = Set.of(
            "change-me", "changeme", "secret", "password", "test", "dev", "razorpay_webhook_secret");

    private final AppProperties appProperties;
    private final Environment environment;

    @PostConstruct
    void validate() {
        boolean prod = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        AppProperties.RazorpayProperties rzp = appProperties.getRazorpay();
        if (rzp == null) {
            if (prod) {
                throw new IllegalStateException("Production requires app.razorpay configuration for Premium billing");
            }
            return;
        }

        boolean keysPresent = rzp.isConfigured();
        boolean webhookOk = isStrongSecret(rzp.getWebhookSecret());

        if (!keysPresent) {
            if (prod) {
                log.info("Premium Razorpay billing not enabled (keys/plan unset) — skipping Premium secret gate");
            } else {
                log.warn("Premium Razorpay keys/plan not configured — subscription checkout inactive in non-prod");
            }
            return;
        }

        if (!webhookOk) {
            if (prod) {
                throw new IllegalStateException(
                        "Production Premium billing requires a strong RAZORPAY_WEBHOOK_SECRET "
                                + "(independent of booking-payment webhook secret)");
            }
            log.warn("Premium RAZORPAY_WEBHOOK_SECRET missing or weak — webhooks will fail verification");
            return;
        }

        if (prod) {
            log.info("Production Premium Razorpay secrets validated (keyId/plan/webhook)");
        }
    }

    static boolean isStrongSecret(String secret) {
        if (secret == null || secret.isBlank()) {
            return false;
        }
        String trimmed = secret.trim();
        if (trimmed.length() < 16) {
            return false;
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        return !INSECURE.contains(lower);
    }
}
