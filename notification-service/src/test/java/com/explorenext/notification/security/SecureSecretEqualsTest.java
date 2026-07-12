package com.explorenext.notification.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SecureSecretEqualsTest {

    @Test
    void matches_and_rejects() {
        String expected = "notification-internal-key-32chars!!";
        assertThat(SecureSecretEquals.matches(expected, expected)).isTrue();
        assertThat(SecureSecretEquals.matches(null, expected)).isFalse();
        assertThat(SecureSecretEquals.matches(expected, " ")).isFalse();
        assertThat(SecureSecretEquals.matches(expected, "different-length-key")).isFalse();
    }
}
