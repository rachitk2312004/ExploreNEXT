package com.explorenext.auth.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SecuritySecretsValidatorTest {

    @Test
    void rejectsDefaultBlankAndShortKeys() {
        assertThat(SecuritySecretsValidator.isStrongInternalKey(null)).isFalse();
        assertThat(SecuritySecretsValidator.isStrongInternalKey("")).isFalse();
        assertThat(SecuritySecretsValidator.isStrongInternalKey("explorenext-internal-dev")).isFalse();
        assertThat(SecuritySecretsValidator.isStrongInternalKey("short")).isFalse();
        assertThat(SecuritySecretsValidator.isStrongInternalKey("x".repeat(31))).isFalse();
    }

    @Test
    void acceptsStrongNonDefaultKey() {
        assertThat(SecuritySecretsValidator.isStrongInternalKey(
                "prod-internal-service-key-with-enough-entropy-01")).isTrue();
    }
}
