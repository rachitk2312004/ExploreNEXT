package com.explorenext.auth.controller;

import com.explorenext.auth.config.TestBeansConfig;
import com.explorenext.auth.dto.request.LoginRequest;
import com.explorenext.auth.dto.request.RegisterRequest;
import com.explorenext.auth.dto.request.VerifySubscriptionPaymentRequest;
import com.explorenext.auth.entity.Role;
import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserRole;
import com.explorenext.auth.enums.RegistrationRole;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.enums.SubscriptionStatus;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.repository.RoleRepository;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.UserRepository;
import com.explorenext.auth.subscription.RazorpaySubscriptionGateway;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestBeansConfig.class)
@TestPropertySource(properties = {
        "app.jwt.secret=dGVzdC1zZWNyZXQta2V5LW1pbmltdW0tMzItY2hhcmFjdGVycy1sb25nLWZvci1oczI1Ng==",
        "app.dev.auto-verify-email=true",
        "app.razorpay.key-id=rzp_test_key",
        "app.razorpay.key-secret=test_razorpay_secret",
        "app.razorpay.webhook-secret=whsec_test_webhook",
        "app.razorpay.plan-id=plan_premium_test",
        "app.razorpay.reconciliation-enabled=false"
})
class SubscriptionBillingIntegrationTest {

    private static final String WEBHOOK_SECRET = "whsec_test_webhook";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private SubscriptionRepository subscriptionRepository;
    @Autowired private RoleRepository roleRepository;

    @MockBean private JavaMailSender javaMailSender;
    @MockBean private RazorpaySubscriptionGateway razorpayGateway;

    private String accessToken;
    private User user;

    @BeforeEach
    void setUp() throws Exception {
        when(razorpayGateway.isConfigured()).thenReturn(true);

        String email = "sub-int-" + UUID.randomUUID() + "@example.com";
        RegisterRequest reg = new RegisterRequest();
        reg.setFullName("Sub Integration");
        reg.setEmail(email);
        reg.setPassword("Password1!");
        reg.setPhoneNumber(String.format("%010d", Math.abs(System.nanoTime() % 10_000_000_000L)));
        reg.setRole(RegistrationRole.USER);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated());

        LoginRequest login = new LoginRequest();
        login.setEmail(email);
        login.setPassword("Password1!");
        String loginJson = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        accessToken = objectMapper.readTree(loginJson).path("data").path("accessToken").asText();
        user = userRepository.findByEmailAndDeletedFalse(email).orElseThrow();
    }

    @Test
    void unauthenticatedSubscriptionEndpointsAreRejected() throws Exception {
        mockMvc.perform(get("/api/v1/users/subscription/detail"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    assertThat(status).isIn(401, 403, 302);
                });
        mockMvc.perform(post("/api/v1/users/subscription/checkout"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    assertThat(status).isIn(401, 403, 302);
                });
        mockMvc.perform(post("/api/v1/users/subscription/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    assertThat(status).isIn(401, 403, 302);
                });
    }

    @Test
    void checkoutDoesNotExposeKeySecret() throws Exception {
        when(razorpayGateway.createSubscription(any(), any())).thenReturn("sub_test_123");

        mockMvc.perform(post("/api/v1/users/subscription/checkout")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkoutKey").value("rzp_test_key"))
                .andExpect(jsonPath("$.data.subscriptionId").value("sub_test_123"))
                .andExpect(jsonPath("$.data.keySecret").doesNotExist());
    }

    @Test
    void verifyRejectsInvalidSignature() throws Exception {
        when(razorpayGateway.verifySubscriptionPaymentSignature(any(), any(), any())).thenReturn(false);

        VerifySubscriptionPaymentRequest req = new VerifySubscriptionPaymentRequest();
        req.setRazorpayPaymentId("pay_bad");
        req.setRazorpaySubscriptionId("sub_bad");
        req.setRazorpaySignature("invalid");

        mockMvc.perform(post("/api/v1/users/subscription/verify")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());

        Subscription sub = subscriptionRepository.findByUserAndDeletedFalse(user).orElseThrow();
        assertThat(sub.getType()).isEqualTo(SubscriptionType.FREE);
    }

    @Test
    void verifyActivatesPremiumAndGrantsRole() throws Exception {
        Instant end = Instant.now().plus(30, ChronoUnit.DAYS);
        var snapshot = new RazorpaySubscriptionGateway.RazorpaySubscriptionSnapshot(
                "sub_live", "active", user.getId(), Instant.now(), end, false);
        when(razorpayGateway.verifySubscriptionPaymentSignature("pay_ok", "sub_live", "sig_ok")).thenReturn(true);
        when(razorpayGateway.fetchSubscription("sub_live")).thenReturn(snapshot);

        Subscription sub = subscriptionRepository.findByUserAndDeletedFalse(user).orElseThrow();
        sub.setPendingCheckoutSubscriptionId("sub_live");
        sub.setStatus(SubscriptionStatus.PENDING);
        subscriptionRepository.save(sub);

        VerifySubscriptionPaymentRequest req = new VerifySubscriptionPaymentRequest();
        req.setRazorpayPaymentId("pay_ok");
        req.setRazorpaySubscriptionId("sub_live");
        req.setRazorpaySignature("sig_ok");

        mockMvc.perform(post("/api/v1/users/subscription/verify")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subscriptionType").value("PREMIUM"));

        User reloaded = userRepository.findByIdWithRoles(user.getId()).orElseThrow();
        Subscription updated = subscriptionRepository.findByUserAndDeletedFalse(reloaded).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(reloaded.getUserRoles().stream()
                .anyMatch(ur -> ur.getRole().getName() == RoleName.SUBSCRIBED_USER)).isTrue();
    }

    @Test
    void deprecatedUpgradeReturnsGone() throws Exception {
        mockMvc.perform(post("/api/v1/users/subscription/upgrade")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isGone());

        Subscription sub = subscriptionRepository.findByUserAndDeletedFalse(user).orElseThrow();
        assertThat(sub.getType()).isEqualTo(SubscriptionType.FREE);
    }

    @Test
    void webhookRequiresValidSignature() throws Exception {
        String payload = "{\"id\":\"evt_1\",\"event\":\"subscription.charged\",\"payload\":{\"subscription\":{\"entity\":{\"id\":\"sub_w1\"}}}}";

        mockMvc.perform(post("/api/v1/webhooks/razorpay/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload)
                        .header("X-Razorpay-Signature", "bad"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void webhookProcessesValidSignature() throws Exception {
        Subscription sub = subscriptionRepository.findByUserAndDeletedFalse(user).orElseThrow();
        sub.setExternalSubscriptionId("sub_webhook");
        sub.setStatus(SubscriptionStatus.PENDING);
        subscriptionRepository.save(sub);

        Instant end = Instant.now().plus(30, ChronoUnit.DAYS);
        var snapshot = new RazorpaySubscriptionGateway.RazorpaySubscriptionSnapshot(
                "sub_webhook", "active", user.getId(), Instant.now(), end, false);
        when(razorpayGateway.fetchSubscription("sub_webhook")).thenReturn(snapshot);

        String payload = """
                {"id":"evt_wh_1","event":"subscription.activated","payload":{"subscription":{"entity":{"id":"sub_webhook","notes":{"userId":"%s"}}}}}}
                """.formatted(user.getId());
        String sig = hmac(payload, WEBHOOK_SECRET);
        when(razorpayGateway.verifyWebhookSignature(payload, sig)).thenReturn(true);
        when(razorpayGateway.parseWebhook(payload)).thenReturn(
                new RazorpaySubscriptionGateway.ParsedWebhookEvent(
                        "evt_wh_1", "subscription.activated", "sub_webhook", user.getId(), null));

        mockMvc.perform(post("/api/v1/webhooks/razorpay/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload)
                        .header("X-Razorpay-Signature", sig))
                .andExpect(status().isOk());

        Subscription updated = subscriptionRepository.findByUserAndDeletedFalse(user).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
    }

    @Test
    void cancelAtPeriodEndKeepsEntitlementUntilPeriodEnd() throws Exception {
        grantPremium(user, Instant.now().plus(10, ChronoUnit.DAYS));
        doNothing().when(razorpayGateway).cancelAtPeriodEnd("sub_cancel");

        mockMvc.perform(post("/api/v1/users/subscription/cancel")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        User reloaded = userRepository.findByIdWithRoles(user.getId()).orElseThrow();
        Subscription sub = subscriptionRepository.findByUserAndDeletedFalse(reloaded).orElseThrow();
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.CANCEL_AT_PERIOD_END);
        assertThat(reloaded.getUserRoles().stream()
                .anyMatch(ur -> ur.getRole().getName() == RoleName.SUBSCRIBED_USER)).isTrue();
    }

    private void grantPremium(User u, Instant periodEnd) {
        Subscription sub = subscriptionRepository.findByUserAndDeletedFalse(u).orElseThrow();
        sub.setType(SubscriptionType.PREMIUM);
        sub.setStatus(SubscriptionStatus.ACTIVE);
        sub.setActive(true);
        sub.setExternalSubscriptionId("sub_cancel");
        sub.setCurrentPeriodEnd(periodEnd);
        sub.setLastSyncedPeriodEnd(periodEnd);
        subscriptionRepository.save(sub);

        Role subscribed = roleRepository.findByNameAndDeletedFalse(RoleName.SUBSCRIBED_USER).orElseThrow();
        User reloaded = userRepository.findByIdWithRoles(u.getId()).orElseThrow();
        reloaded.getUserRoles().add(UserRole.builder().user(reloaded).role(subscribed).build());
        userRepository.save(reloaded);
        user = reloaded;
    }

    private static String hmac(String payload, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }
}
