package com.explorenext.auth.controller;

import com.explorenext.auth.config.TestBeansConfig;
import com.explorenext.auth.dto.request.LoginRequest;
import com.explorenext.auth.dto.request.RegisterRequest;
import com.explorenext.auth.dto.request.VerifyEmailRequest;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.RegistrationRole;
import com.explorenext.auth.repository.EmailVerificationTokenRepository;
import com.explorenext.auth.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(
    properties = {
      "app.jwt.secret=test-secret-key-minimum-32-characters-long-for-hs256",
      "app.dev.auto-verify-email=false"
    })
@Import(TestBeansConfig.class)
class EmailVerificationIntegrationTest {

  private static final Pattern OTP_PATTERN =
      Pattern.compile("verification code is: (\\d{6})");

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private UserRepository userRepository;
  @Autowired private EmailVerificationTokenRepository emailVerificationTokenRepository;

  @MockBean private JavaMailSender javaMailSender;

  @Test
  void registration_sendsOtp_andUserRemainsUnverified() throws Exception {
    String email = "verify-flow-" + UUID.randomUUID() + "@example.com";
    RegisterRequest request = buildRegisterRequest(email);

    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.emailVerified").value(false));

    User user =
        userRepository
            .findByEmailAndDeletedFalse(email)
            .orElseThrow(() -> new AssertionError("User not persisted"));
    assertThat(user.isEmailVerified()).isFalse();
    assertThat(user.isActive()).isFalse();
    assertThat(emailVerificationTokenRepository
            .findFirstByUserIdAndUsedFalseAndDeletedFalseOrderByCreatedAtDesc(user.getId()))
        .isPresent();

    ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
    verify(javaMailSender, timeout(5000).atLeastOnce()).send(mailCaptor.capture());
    assertThat(mailCaptor.getValue().getTo()[0]).isEqualTo(email);
    assertThat(mailCaptor.getValue().getText()).contains("verification code is:");
  }

  @Test
  void loginBeforeVerification_isRejected() throws Exception {
    String email = "unverified-login-" + UUID.randomUUID() + "@example.com";
    register(email);

    LoginRequest login = new LoginRequest();
    login.setEmail(email);
    login.setPassword("Password1!");

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.errors.code").value("EMAIL_NOT_VERIFIED"));
  }

  @Test
  void verifyWithInvalidOtp_isRejected() throws Exception {
    String email = "bad-otp-" + UUID.randomUUID() + "@example.com";
    register(email);

    VerifyEmailRequest verify = new VerifyEmailRequest();
    verify.setEmail(email);
    verify.setOtp("000000");

    mockMvc
        .perform(
            post("/api/v1/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(verify)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void resendVerification_sendsNewOtp_andVerifyThenLoginSucceeds() throws Exception {
    String email = "resend-verify-" + UUID.randomUUID() + "@example.com";
    register(email);

    mockMvc
        .perform(post("/api/v1/auth/resend-verification").param("email", email))
        .andExpect(status().isOk());

    ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
    verify(javaMailSender, timeout(5000).atLeast(2)).send(mailCaptor.capture());
    SimpleMailMessage latestMail = mailCaptor.getAllValues().get(mailCaptor.getAllValues().size() - 1);
    String otp = extractOtp(latestMail.getText());

    VerifyEmailRequest verify = new VerifyEmailRequest();
    verify.setEmail(email);
    verify.setOtp(otp);

    mockMvc
        .perform(
            post("/api/v1/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(verify)))
        .andExpect(status().isOk());

    User user =
        userRepository
            .findByEmailAndDeletedFalse(email)
            .orElseThrow(() -> new AssertionError("User not found"));
    assertThat(user.isEmailVerified()).isTrue();
    assertThat(user.isActive()).isTrue();
  }

  private void register(String email) throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(buildRegisterRequest(email))))
        .andExpect(status().isCreated());
  }

  private static RegisterRequest buildRegisterRequest(String email) {
    RegisterRequest request = new RegisterRequest();
    request.setFullName("Verify Flow User");
    request.setEmail(email);
    request.setPassword("Password1!");
    request.setPhoneNumber(String.format("%010d", Math.abs(System.nanoTime() % 10_000_000_000L)));
    request.setRole(RegistrationRole.USER);
    return request;
  }

  private static String extractOtp(String body) {
    Matcher matcher = OTP_PATTERN.matcher(body);
    if (!matcher.find()) {
      throw new AssertionError("OTP not found in email body: " + body);
    }
    return matcher.group(1);
  }
}
