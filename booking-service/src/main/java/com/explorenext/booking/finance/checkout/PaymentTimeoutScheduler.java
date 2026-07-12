package com.explorenext.booking.finance.checkout;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Expires pending payment checkouts and releases inventory via {@link BookingPaymentBridge}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentTimeoutScheduler {
    private final BookingCheckoutService bookingCheckoutService;

    @Scheduled(fixedDelayString = "${app.payment.timeout-scan-ms:60000}", initialDelay = 45000)
    public void expireStaleCheckouts() {
        try {
            int n = bookingCheckoutService.expireStaleCheckouts();
            if (n > 0) {
                log.info("Payment timeout scheduler expired {} checkouts", n);
            }
        } catch (Exception ex) {
            log.error("Payment timeout scheduler failed: {}", ex.getMessage());
        }
    }
}
