package com.explorenext.booking.finance.payout.spi;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * RazorpayX payout rail placeholder. Not production-ready — never confirms PAID.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RazorpayXPayoutProvider implements PayoutProvider {
    public static final String PROVIDER_ID = "RAZORPAYX";

    private final AppProperties appProperties;

    @Override
    public String providerId() {
        return PROVIDER_ID;
    }

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public PayoutResult initiatePayout(PayoutRequest request) {
        log.warn("RazorpayX payout refused for payoutId={} (rail not production-ready)",
                request != null ? request.payoutId() : null);
        if (!appProperties.getPayment().getRazorpay().isConfigured()) {
            throw new BookingException(
                    "Payout provider is unavailable",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "PAYOUT_PROVIDER_UNAVAILABLE");
        }
        throw new BookingException(
                "Payout provider is unavailable",
                HttpStatus.SERVICE_UNAVAILABLE,
                "PAYOUT_PROVIDER_UNAVAILABLE");
    }
}
