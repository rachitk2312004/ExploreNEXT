package com.explorenext.auth.service;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Arrays;

/**
 * Synchronous email delivery. In production/staging, misconfiguration or SMTP failures
 * throw {@link AuthException} so callers do not report success when mail was not sent.
 * Dev/test may log and continue when {@code app.email.fail-open=true} or profile is {@code dev}/{@code test}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final AppProperties appProperties;
    private final Environment environment;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.properties.mail.smtp.from:}")
    private String mailFrom;

    @Value("${app.email.fail-open:false}")
    private boolean failOpenConfigured;

    public void sendVerificationOtp(String to, String otp) {
        int minutes = appProperties.getEmailVerificationOtpExpirationMinutes();
        send(to, "Your Explore Next verification code",
                "Welcome to Explore Next!\n\nYour email verification code is: " + otp +
                        "\n\nEnter this code in the app to verify your account. It expires in " + minutes + " minutes." +
                        "\n\nIf you did not create an account, you can ignore this email.");
    }

    public void sendPasswordResetEmail(String to, String token) {
        String link = appProperties.getFrontendUrl() + "/reset-password?token=" + token;
        send(to, "Reset your Explore Next password",
                "You requested a password reset.\n\nClick the link below to reset your password:\n" + link +
                        "\n\nThis link expires in " + appProperties.getPasswordResetExpirationHours() + " hour(s).");
    }

    void send(String to, String subject, String body) {
        if (!StringUtils.hasText(mailUsername) || !StringUtils.hasText(mailFrom)) {
            handleDeliveryFailure(to, subject, body, "Email is not configured");
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception e) {
            log.warn("Failed to send email to {}: {}", to, e.getMessage());
            handleDeliveryFailure(to, subject, body, "Email delivery failed");
        }
    }

    private void handleDeliveryFailure(String to, String subject, String body, String reason) {
        if (allowFailOpen()) {
            logDevEmailFallback(to, subject, body);
            return;
        }
        throw new AuthException(
                "Unable to send email. Please try again later.",
                ErrorCode.INTERNAL_ERROR,
                HttpStatus.SERVICE_UNAVAILABLE);
    }

    private boolean allowFailOpen() {
        if (failOpenConfigured) {
            return true;
        }
        var profiles = Arrays.asList(environment.getActiveProfiles());
        return profiles.contains("dev") || profiles.contains("test");
    }

    private void logDevEmailFallback(String to, String subject, String body) {
        log.info(
                "DEV/TEST email fallback for {} (subject: {}). Configure MAIL_USERNAME and MAIL_FROM for real delivery.\n{}",
                to,
                subject,
                body);
    }
}
