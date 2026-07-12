package com.explorenext.booking.finance.payout.spi;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Resolves the configured payout rail. Production never falls back to MOCK_BANK.
 */
@Slf4j
@Component
public class PayoutProviderRegistry {
    public static final String MOCK_BANK = "MOCK_BANK";
    public static final String RAZORPAYX = "RAZORPAYX";
    public static final String DISABLED = "DISABLED";

    private final Map<String, PayoutProvider> providers;
    private final AppProperties appProperties;
    private final Environment environment;

    public PayoutProviderRegistry(List<PayoutProvider> beans, AppProperties appProperties, Environment environment) {
        this.providers = beans.stream()
                .collect(Collectors.toUnmodifiableMap(PayoutProvider::providerId, Function.identity(), (a, b) -> a));
        this.appProperties = appProperties;
        this.environment = environment;
    }

    public String configuredProviderId() {
        String raw = appProperties.getPayment().getPayout().getProvider();
        if (raw == null || raw.isBlank()) {
            return DISABLED;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if ("MOCK".equals(normalized)) {
            return MOCK_BANK;
        }
        return normalized;
    }

    /**
     * Returns the rail that may execute withdrawals, or throws {@code PAYOUT_PROVIDER_UNAVAILABLE}.
     */
    public PayoutProvider requireExecutable() {
        String configured = configuredProviderId();
        if (DISABLED.equals(configured)) {
            throw unavailable("Partner payouts are disabled");
        }
        if (MOCK_BANK.equals(configured)) {
            if (isProd()) {
                throw unavailable("MOCK_BANK payouts are not allowed in production");
            }
            PayoutProvider mock = providers.get(MOCK_BANK);
            if (mock == null) {
                throw unavailable("MOCK_BANK payout provider is not registered");
            }
            return mock;
        }
        if (RAZORPAYX.equals(configured)) {
            PayoutProvider razorpayX = providers.get(RAZORPAYX);
            if (razorpayX == null || !razorpayX.isAvailable()) {
                throw unavailable("RazorpayX payouts are not available");
            }
            return razorpayX;
        }
        throw unavailable("Unknown payout provider: " + configured);
    }

    public boolean isExecutionEnabled() {
        try {
            requireExecutable();
            return true;
        } catch (BookingException ex) {
            return false;
        }
    }

    public PayoutProvider getById(String id) {
        PayoutProvider provider = providers.get(id);
        if (provider == null) {
            throw new BookingException("Payout provider not supported: " + id, HttpStatus.BAD_REQUEST);
        }
        return provider;
    }

    private BookingException unavailable(String message) {
        log.warn("Payout execution blocked: {}", message);
        return new BookingException(message, HttpStatus.SERVICE_UNAVAILABLE, "PAYOUT_PROVIDER_UNAVAILABLE");
    }

    private boolean isProd() {
        return Arrays.asList(environment.getActiveProfiles()).contains("prod");
    }
}
