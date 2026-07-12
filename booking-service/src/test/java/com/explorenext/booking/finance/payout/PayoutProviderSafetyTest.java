package com.explorenext.booking.finance.payout;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.payout.spi.MockBankPayoutProvider;
import com.explorenext.booking.finance.payout.spi.PayoutProviderRegistry;
import com.explorenext.booking.finance.payout.spi.RazorpayXPayoutProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PayoutProviderSafetyTest {

    @Mock Environment environment;

    @Test
    void mockBankBean_cannotExecuteInProdEvenIfConfigured() {
        AppProperties props = new AppProperties();
        props.getPayment().getPayout().setProvider("MOCK");
        when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});

        // Prod profile does not register MockBankPayoutProvider; registry must refuse.
        PayoutProviderRegistry registry = new PayoutProviderRegistry(
                List.of(new RazorpayXPayoutProvider(props)),
                props,
                environment);

        assertThatThrownBy(registry::requireExecutable)
                .isInstanceOf(BookingException.class)
                .satisfies(ex -> {
                    BookingException be = (BookingException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("PAYOUT_PROVIDER_UNAVAILABLE");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                });
    }

    @Test
    void prodValidator_rejectsMock() {
        AppProperties props = new AppProperties();
        props.getPayment().getPayout().setProvider("MOCK_BANK");
        when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});

        PayoutSecretsValidator validator = new PayoutSecretsValidator(props, environment);
        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not allowed in production");
    }

    @Test
    void prodValidator_rejectsRazorpayXUntilReady() {
        AppProperties props = new AppProperties();
        props.getPayment().getPayout().setProvider("RAZORPAYX");
        when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});

        PayoutSecretsValidator validator = new PayoutSecretsValidator(props, environment);
        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not production-ready");
    }

    @Test
    void prodValidator_allowsDisabled() {
        AppProperties props = new AppProperties();
        props.getPayment().getPayout().setProvider("DISABLED");
        when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});

        new PayoutSecretsValidator(props, environment).validate();
    }

    @Test
    void nonProd_mockIsExecutable() {
        AppProperties props = new AppProperties();
        props.getPayment().getPayout().setProvider("MOCK");
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});

        PayoutProviderRegistry registry = new PayoutProviderRegistry(
                List.of(new MockBankPayoutProvider(), new RazorpayXPayoutProvider(props)),
                props,
                environment);

        assertThat(registry.requireExecutable().providerId()).isEqualTo("MOCK_BANK");
        assertThat(registry.isExecutionEnabled()).isTrue();
    }
}
