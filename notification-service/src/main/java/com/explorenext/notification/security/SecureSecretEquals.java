package com.explorenext.notification.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Constant-time comparison for shared secrets (internal service keys, etc.).
 * Null / blank / different-length values never match.
 */
public final class SecureSecretEquals {
    private SecureSecretEquals() {}

    public static boolean matches(String expected, String provided) {
        if (expected == null || provided == null) {
            return false;
        }
        if (expected.isEmpty() || provided.isEmpty()) {
            return false;
        }
        byte[] a = expected.getBytes(StandardCharsets.UTF_8);
        byte[] b = provided.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(a, b);
    }
}
