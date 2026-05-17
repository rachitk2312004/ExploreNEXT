package com.explorenext.auth.util;

import java.util.regex.Pattern;

public final class ValidationUtils {

    private static final Pattern AADHAAR_PATTERN = Pattern.compile("^[2-9]\\d{11}$");
    private static final Pattern STRONG_PASSWORD = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).{8,}$");

    private ValidationUtils() {
    }

    public static boolean isValidAadhaar(String aadhaar) {
        return aadhaar != null && AADHAAR_PATTERN.matcher(aadhaar.replaceAll("\\s", "")).matches();
    }

    public static boolean isStrongPassword(String password) {
        return password != null && STRONG_PASSWORD.matcher(password).matches();
    }
}
