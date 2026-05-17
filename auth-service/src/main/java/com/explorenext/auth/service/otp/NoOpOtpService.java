package com.explorenext.auth.service.otp;

import org.springframework.stereotype.Service;

@Service
public class NoOpOtpService implements OtpService {

    @Override
    public void sendOtp(String countryCode, String phoneNumber) {
        throw new UnsupportedOperationException("Phone OTP is not yet implemented. Firebase integration pending.");
    }

    @Override
    public boolean verifyOtp(String countryCode, String phoneNumber, String otp) {
        throw new UnsupportedOperationException("Phone OTP is not yet implemented. Firebase integration pending.");
    }
}
