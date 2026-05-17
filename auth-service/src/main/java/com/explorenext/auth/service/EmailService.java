package com.explorenext.auth.service;

import com.explorenext.auth.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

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

    @Async
    public void sendVerificationOtp(String to, String otp) {
        int minutes = appProperties.getEmailVerificationOtpExpirationMinutes();
        send(to, "Your Explore Next verification code",
                "Welcome to Explore Next!\n\nYour email verification code is: " + otp +
                        "\n\nEnter this code in the app to verify your account. It expires in " + minutes + " minutes." +
                        "\n\nIf you did not create an account, you can ignore this email.");
    }

    @Async
    public void sendPasswordResetEmail(String to, String token) {
        String link = appProperties.getFrontendUrl() + "/reset-password?token=" + token;
        send(to, "Reset your Explore Next password",
                "You requested a password reset.\n\nClick the link below to reset your password:\n" + link +
                        "\n\nThis link expires in " + appProperties.getPasswordResetExpirationHours() + " hour(s).");
    }

    private void send(String to, String subject, String body) {
        if (!StringUtils.hasText(mailUsername) || !StringUtils.hasText(mailFrom)) {
            logDevEmailFallback(to, subject, body);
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
            logDevEmailFallback(to, subject, body);
        }
    }

    private void logDevEmailFallback(String to, String subject, String body) {
        if (!java.util.Arrays.asList(environment.getActiveProfiles()).contains("dev")) {
            return;
        }
        log.info(
                "DEV email fallback for {} (subject: {}). Gmail requires MAIL_FROM to match MAIL_USERNAME and a valid app password.\n{}",
                to,
                subject,
                body);
    }
}
