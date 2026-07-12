package com.explorenext.booking.finance;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.payment.PaymentProviderSelector;
import com.explorenext.booking.finance.payment.PaymentSecretsValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.*;

class PaymentProviderTrustTest {

    private AppProperties props;
    private MockEnvironment env;

    @BeforeEach
    void setUp() {
        props = new AppProperties();
        props.getPayment().setProvider("RAZORPAY");
        props.getPayment().getRazorpay().setKeyId("rzp_test_key");
        props.getPayment().getRazorpay().setKeySecret("rzp_test_secret");
        props.getPayment().getRazorpay().setWebhookSecret("whsec");
        env = new MockEnvironment();
    }

    @Test
    void clientRequestedMockIsIgnoredWhenConfiguredRazorpay() {
        PaymentProviderSelector selector = new PaymentProviderSelector(props, env);
        assertEquals(PaymentProviderType.RAZORPAY, selector.resolve(PaymentProviderType.MOCK));
        assertEquals(PaymentProviderType.RAZORPAY, selector.resolve(PaymentProviderType.STRIPE));
        assertEquals(PaymentProviderType.RAZORPAY, selector.resolve(PaymentProviderType.PAYPAL));
        assertEquals(PaymentProviderType.RAZORPAY, selector.resolve(null));
    }

    @Test
    void prodStartupFailsWhenMockConfigured() {
        env.setActiveProfiles("prod");
        props.getPayment().setProvider("MOCK");
        PaymentSecretsValidator validator = new PaymentSecretsValidator(props, env);
        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(ex.getMessage().contains("MOCK"));
    }

    @Test
    void prodStartupFailsWhenStripeConfigured() {
        env.setActiveProfiles("prod");
        props.getPayment().setProvider("STRIPE");
        PaymentSecretsValidator validator = new PaymentSecretsValidator(props, env);
        assertThrows(IllegalStateException.class, validator::validate);
    }

    @Test
    void prodStartupFailsWhenRazorpayKeysMissing() {
        env.setActiveProfiles("prod");
        props.getPayment().setProvider("RAZORPAY");
        props.getPayment().getRazorpay().setKeyId("");
        props.getPayment().getRazorpay().setKeySecret("");
        PaymentSecretsValidator validator = new PaymentSecretsValidator(props, env);
        assertThrows(IllegalStateException.class, validator::validate);
    }

    @Test
    void nonProdAllowsMockProvider() {
        env.setActiveProfiles("dev");
        props.getPayment().setProvider("MOCK");
        PaymentSecretsValidator validator = new PaymentSecretsValidator(props, env);
        assertDoesNotThrow(validator::validate);
        PaymentProviderSelector selector = new PaymentProviderSelector(props, env);
        assertEquals(PaymentProviderType.MOCK, selector.resolve(PaymentProviderType.RAZORPAY));
    }

    @Test
    void prodRejectsMockEvenIfClientForcesItViaConfiguredFallbackPath() {
        env.setActiveProfiles("prod");
        props.getPayment().setProvider("MOCK");
        PaymentProviderSelector selector = new PaymentProviderSelector(props, env);
        assertThrows(BookingException.class, () -> selector.resolve(PaymentProviderType.RAZORPAY));
    }
}
