package com.explorenext.booking.finance.payment;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/**
 * Server-side payment provider selection. Client-supplied provider values are never trusted.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentProviderSelector {

    private static final Set<PaymentProviderType> NON_PROD_ONLY =
            EnumSet.of(PaymentProviderType.MOCK, PaymentProviderType.STRIPE, PaymentProviderType.PAYPAL);

    private final AppProperties appProperties;
    private final Environment environment;

    /**
     * Resolves the gateway from server configuration only.
     * {@code requested} is ignored (retained for call-site compatibility during migration).
     */
    public PaymentProviderType resolve(PaymentProviderType ignoredClientRequest) {
        PaymentProviderType configured = configuredProvider();
        if (isProd() && NON_PROD_ONLY.contains(configured)) {
            throw new BookingException(
                    "Payment provider " + configured + " is not allowed in production",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
        if (configured == PaymentProviderType.RAZORPAY
                && !appProperties.getPayment().getRazorpay().isConfigured()) {
            if (isProd()) {
                throw new BookingException(
                        "Razorpay is not configured", HttpStatus.INTERNAL_SERVER_ERROR);
            }
            log.warn("RAZORPAY selected but keys missing — using MOCK for local/test checkout");
            return PaymentProviderType.MOCK;
        }
        return configured;
    }

    public PaymentProviderType configuredProvider() {
        String configured = appProperties.getPayment().getProvider();
        try {
            return PaymentProviderType.valueOf(configured.trim().toUpperCase());
        } catch (Exception ex) {
            throw new BookingException("Invalid PAYMENT_PROVIDER: " + configured, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public boolean isProd() {
        return Arrays.asList(environment.getActiveProfiles()).contains("prod");
    }

    public static boolean isNonProdOnly(PaymentProviderType type) {
        return type != null && NON_PROD_ONLY.contains(type);
    }
}
