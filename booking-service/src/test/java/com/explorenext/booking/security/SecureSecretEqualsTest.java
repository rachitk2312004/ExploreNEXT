package com.explorenext.booking.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SecureSecretEqualsTest {

    @Test
    void matches_and_rejects() {
        String expected = "booking-internal-service-key-32chars!";
        assertThat(SecureSecretEquals.matches(expected, expected)).isTrue();
        assertThat(SecureSecretEquals.matches(expected, null)).isFalse();
        assertThat(SecureSecretEquals.matches(expected, "")).isFalse();
        assertThat(SecureSecretEquals.matches(expected, "nope")).isFalse();
        assertThat(SecureSecretEquals.matches(expected, expected + "extra")).isFalse();
    }
}
