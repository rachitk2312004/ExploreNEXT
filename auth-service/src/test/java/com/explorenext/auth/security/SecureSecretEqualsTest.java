package com.explorenext.auth.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SecureSecretEqualsTest {

    @Test
    void matches_equalSecrets() {
        assertThat(SecureSecretEquals.matches("explorenext-internal-prod-key-32chars!!", "explorenext-internal-prod-key-32chars!!"))
                .isTrue();
    }

    @Test
    void rejects_nullBlankDifferentAndMalformed() {
        String expected = "explorenext-internal-prod-key-32chars!!";
        assertThat(SecureSecretEquals.matches(expected, null)).isFalse();
        assertThat(SecureSecretEquals.matches(null, expected)).isFalse();
        assertThat(SecureSecretEquals.matches(expected, "")).isFalse();
        assertThat(SecureSecretEquals.matches("", expected)).isFalse();
        assertThat(SecureSecretEquals.matches(expected, "wrong-key-wrong-key-wrong-key-wrong")).isFalse();
        assertThat(SecureSecretEquals.matches(expected, "short")).isFalse();
        assertThat(SecureSecretEquals.matches(expected, expected + "x")).isFalse();
    }
}
