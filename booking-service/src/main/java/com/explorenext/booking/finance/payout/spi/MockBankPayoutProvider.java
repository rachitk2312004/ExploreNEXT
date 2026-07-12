package com.explorenext.booking.finance.payout.spi;

import com.explorenext.booking.exception.BookingException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Local/test-only payout rail. Never registered under the {@code prod} profile.
 */
@Component
@Profile("!prod")
public class MockBankPayoutProvider implements PayoutProvider {
    @Override
    public String providerId() {
        return "MOCK_BANK";
    }

    @Override
    public PayoutResult initiatePayout(PayoutRequest request) {
        if (request == null || request.payoutId() == null) {
            throw new BookingException("Invalid payout request", HttpStatus.BAD_REQUEST);
        }
        String ref = "MOCK-BANK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new PayoutResult("mock_payout_" + request.payoutId(), ref, "PAID");
    }
}
