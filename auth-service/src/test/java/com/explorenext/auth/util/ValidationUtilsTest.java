package com.explorenext.auth.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidationUtilsTest {

    @Test
    void validAadhaar() {
        assertTrue(ValidationUtils.isValidAadhaar("234567890123"));
    }

    @Test
    void invalidAadhaar() {
        assertFalse(ValidationUtils.isValidAadhaar("123456789012"));
        assertFalse(ValidationUtils.isValidAadhaar("abcd"));
    }

    @Test
    void strongPassword() {
        assertTrue(ValidationUtils.isStrongPassword("Password1!"));
        assertFalse(ValidationUtils.isStrongPassword("weak"));
        assertFalse(ValidationUtils.isStrongPassword("password1!"));
    }
}
