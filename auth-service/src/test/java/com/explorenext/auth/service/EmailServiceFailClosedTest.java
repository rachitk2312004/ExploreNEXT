package com.explorenext.auth.service;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.exception.AuthException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailServiceFailClosedTest {

    @Mock JavaMailSender mailSender;
    @Mock AppProperties appProperties;
    @Mock Environment environment;

    private EmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new EmailService(mailSender, appProperties, environment);
        ReflectionTestUtils.setField(emailService, "mailUsername", "noreply@explorenext.test");
        ReflectionTestUtils.setField(emailService, "mailFrom", "noreply@explorenext.test");
        ReflectionTestUtils.setField(emailService, "failOpenConfigured", false);
        when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});
        when(appProperties.getEmailVerificationOtpExpirationMinutes()).thenReturn(10);
    }

    @Test
    void smtpFailure_throwsInProduction() {
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(org.springframework.mail.SimpleMailMessage.class));

        assertThatThrownBy(() -> emailService.sendVerificationOtp("user@example.com", "123456"))
                .isInstanceOf(AuthException.class)
                .hasMessageContaining("Unable to send email");
    }

    @Test
    void misconfiguredMail_throwsInProduction() {
        ReflectionTestUtils.setField(emailService, "mailUsername", "");
        ReflectionTestUtils.setField(emailService, "mailFrom", "");

        assertThatThrownBy(() -> emailService.sendVerificationOtp("user@example.com", "123456"))
                .isInstanceOf(AuthException.class);
    }
}
