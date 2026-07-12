package com.explorenext.auth.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SubscriptionSecretsValidatorTest {

    @Test
    void rejectsWeakWebhookSecrets() {
        assertThat(SubscriptionSecretsValidator.isStrongSecret(null)).isFalse();
        assertThat(SubscriptionSecretsValidator.isStrongSecret("")).isFalse();
        assertThat(SubscriptionSecretsValidator.isStrongSecret("short")).isFalse();
        assertThat(SubscriptionSecretsValidator.isStrongSecret("change-me")).isFalse();
        assertThat(SubscriptionSecretsValidator.isStrongSecret("prod-razorpay-webhook-secret-01")).isTrue();
    }

    @Test
    void prodFailsWhenBillingConfiguredWithoutWebhookSecret() {
        AppProperties props = new AppProperties();
        props.getRazorpay().setKeyId("rzp_live_key");
        props.getRazorpay().setKeySecret("rzp_live_secret_value");
        props.getRazorpay().setPlanId("plan_premium");
        props.getRazorpay().setWebhookSecret("");

        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        SubscriptionSecretsValidator validator = new SubscriptionSecretsValidator(props, env);

        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("RAZORPAY_WEBHOOK_SECRET");
    }

    @Test
    void prodAllowsDisabledBillingWithoutKeys() {
        AppProperties props = new AppProperties();
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        SubscriptionSecretsValidator validator = new SubscriptionSecretsValidator(props, env);
        validator.validate();
    }
}
