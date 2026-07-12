package com.explorenext.booking.finance.payout;

import com.explorenext.booking.config.AppProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * Fails startup when production payout configuration would allow MOCK or an unfinished rail.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PayoutSecretsValidator {

    private static final Set<String> MOCK_ALIASES = Set.of("MOCK", "MOCK_BANK");

    private final AppProperties appProperties;
    private final Environment environment;

    @PostConstruct
    public void validate() {
        boolean prod = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        String raw = appProperties.getPayment().getPayout().getProvider();
        String configured = raw == null || raw.isBlank()
                ? "DISABLED"
                : raw.trim().toUpperCase(Locale.ROOT);

        if (prod && MOCK_ALIASES.contains(configured)) {
            throw new IllegalStateException(
                    "PAYOUT_PROVIDER=" + configured
                            + " is not allowed in production. Set PAYOUT_PROVIDER=DISABLED "
                            + "(RazorpayX is not production-ready yet).");
        }

        if (prod && "RAZORPAYX".equals(configured)) {
            throw new IllegalStateException(
                    "PAYOUT_PROVIDER=RAZORPAYX is not production-ready. "
                            + "Set PAYOUT_PROVIDER=DISABLED until the RazorpayX rail is fully implemented.");
        }

        if (prod && !"DISABLED".equals(configured)) {
            throw new IllegalStateException(
                    "Invalid PAYOUT_PROVIDER for production: " + configured + ". Use DISABLED.");
        }

        if (!prod && MOCK_ALIASES.contains(configured)) {
            log.info("Payout provider: MOCK_BANK (non-production)");
        } else {
            log.info("Payout provider: {}", configured);
        }
    }
}
