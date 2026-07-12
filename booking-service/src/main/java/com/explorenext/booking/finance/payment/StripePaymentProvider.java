package com.explorenext.booking.finance.payment;

import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!prod")
public class StripePaymentProvider extends AbstractStubPaymentProvider {
    public StripePaymentProvider(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public PaymentProviderType providerType() {
        return PaymentProviderType.STRIPE;
    }

    @Override
    protected String idPrefix() {
        return "pi_";
    }
}
