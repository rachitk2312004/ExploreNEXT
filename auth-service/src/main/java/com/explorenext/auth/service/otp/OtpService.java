package com.explorenext.auth.service.otp;

/**
 * Future-ready interface for phone OTP verification (e.g. Firebase).
 */
public interface OtpService {

    void sendOtp(String countryCode, String phoneNumber);

    boolean verifyOtp(String countryCode, String phoneNumber, String otp);
}
