package com.explorenext.booking.finance.payment;

import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class RazorpayPaymentProvider extends AbstractStubPaymentProvider {
    public RazorpayPaymentProvider(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public PaymentProviderType providerType() {
        return PaymentProviderType.RAZORPAY;
    }

    @Override
    protected String idPrefix() {
        return "rzp_";
    }
}
