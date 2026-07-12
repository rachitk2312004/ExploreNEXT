package com.explorenext.booking.finance.payment;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Fails startup when production payment configuration is unsafe or incomplete.
 * MOCK / STRIPE / PAYPAL are allowed only outside the {@code prod} profile.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentSecretsValidator {

    private final AppProperties appProperties;
    private final Environment environment;

    @PostConstruct
    public void validate() {
        boolean prod = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        String configured = appProperties.getPayment().getProvider();
        PaymentProviderType provider;
        try {
            provider = PaymentProviderType.valueOf(configured.trim().toUpperCase());
        } catch (Exception ex) {
            throw new IllegalStateException("Invalid PAYMENT_PROVIDER: " + configured);
        }

        if (prod && PaymentProviderSelector.isNonProdOnly(provider)) {
            throw new IllegalStateException(
                    "PAYMENT_PROVIDER=" + provider
                            + " is not allowed in production. Use RAZORPAY with real credentials.");
        }

        if (provider == PaymentProviderType.RAZORPAY) {
            AppProperties.RazorpayProperties rzp = appProperties.getPayment().getRazorpay();
            if (!rzp.isConfigured()) {
                if (prod) {
                    throw new IllegalStateException(
                            "PAYMENT_PROVIDER=RAZORPAY requires RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET");
                }
                log.warn("PAYMENT_PROVIDER=RAZORPAY but Razorpay keys are missing — "
                        + "provider inactive in dev; set keys or use PAYMENT_PROVIDER=MOCK");
                return;
            }
            if (prod && !rzp.isWebhookConfigured()) {
                throw new IllegalStateException(
                        "Production Razorpay requires RAZORPAY_WEBHOOK_SECRET for webhook verification");
            }
            log.info("Payment provider: RAZORPAY (keyId configured)");
        } else {
            log.info("Payment provider: {} (non-production)", provider);
        }
    }
}
