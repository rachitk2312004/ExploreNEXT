package com.explorenext.auth.subscription;

import com.explorenext.auth.config.TestBeansConfig;
import com.explorenext.auth.entity.Role;
import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserRole;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.enums.SubscriptionStatus;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.repository.RoleRepository;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestBeansConfig.class)
class SubscriptionLifecycleIntegrationTest {

    @Autowired private SubscriptionLifecycleService lifecycleService;
    @Autowired private UserRepository userRepository;
    @Autowired private SubscriptionRepository subscriptionRepository;
    @Autowired private RoleRepository roleRepository;

    @MockBean private JavaMailSender javaMailSender;

    private User user;
    private Subscription subscription;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .email("lifecycle-" + System.nanoTime() + "@example.com")
                .fullName("Lifecycle User")
                .passwordHash("hash")
                .active(true)
                .emailVerified(true)
                .countryCode("+91")
                .phoneNumber("9123456789")
                .build();
        user = userRepository.save(user);

        Role userRole = roleRepository.findByNameAndDeletedFalse(RoleName.USER).orElseThrow();
        user.getUserRoles().add(UserRole.builder().user(user).role(userRole).build());
        user = userRepository.save(user);

        subscription = Subscription.builder()
                .user(user)
                .type(SubscriptionType.FREE)
                .status(SubscriptionStatus.FREE)
                .active(true)
                .build();
        subscription = subscriptionRepository.save(subscription);
        user.setSubscription(subscription);
    }

    private User reloadUser() {
        return userRepository.findByIdWithRoles(user.getId()).orElseThrow();
    }

    private Subscription reloadSubscription() {
        return subscriptionRepository.findByUserAndDeletedFalse(reloadUser()).orElseThrow();
    }

    @Test
    void fullLifecycleFromFreeToRevoked() {
        lifecycleService.markCheckoutPending(subscription, "sub_lc_1", "plan_test");
        subscription = reloadSubscription();
        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.PENDING);
        assertThat(lifecycleService.isPremiumEntitled(subscription)).isFalse();

        Instant periodEnd = Instant.now().plus(30, ChronoUnit.DAYS);
        user = reloadUser();
        lifecycleService.activateFromVerifiedPayment(
                user, subscription, "sub_lc_1", "pay_1", "plan_test",
                Instant.now(), periodEnd, false, "active");
        user = reloadUser();
        subscription = reloadSubscription();
        assertThat(lifecycleService.isPremiumEntitled(subscription)).isTrue();
        assertHasRole(RoleName.SUBSCRIBED_USER);

        lifecycleService.scheduleCancellationAtPeriodEnd(user, subscription);
        user = reloadUser();
        subscription = reloadSubscription();
        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.CANCEL_AT_PERIOD_END);
        assertThat(lifecycleService.isPremiumEntitled(subscription)).isTrue();

        lifecycleService.revokePremium(user, subscription);
        user = reloadUser();
        subscription = reloadSubscription();
        assertThat(subscription.getType()).isEqualTo(SubscriptionType.FREE);
        assertThat(lifecycleService.isPremiumEntitled(subscription)).isFalse();
        assertHasRole(RoleName.USER);
        assertNoRole(RoleName.SUBSCRIBED_USER);
    }

    @Test
    void paymentFailedRevokesPremiumImmediately() {
        Instant periodEnd = Instant.now().plus(30, ChronoUnit.DAYS);
        user = reloadUser();
        lifecycleService.activateFromVerifiedPayment(
                user, subscription, "sub_pf", "pay_pf", "plan_test",
                Instant.now(), periodEnd, false, "active");
        user = reloadUser();
        subscription = reloadSubscription();

        lifecycleService.handlePaymentFailed(user, subscription);
        user = reloadUser();
        subscription = reloadSubscription();

        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.PAST_DUE);
        assertThat(lifecycleService.isPremiumEntitled(subscription)).isFalse();
        assertNoRole(RoleName.SUBSCRIBED_USER);
    }

    @Test
    void staleSnapshotWithOlderPeriodIsIgnored() {
        Instant newerEnd = Instant.now().plus(30, ChronoUnit.DAYS);
        user = reloadUser();
        lifecycleService.activateFromVerifiedPayment(
                user, subscription, "sub_stale", "pay_stale", "plan_test",
                Instant.now(), newerEnd, false, "active");
        user = reloadUser();
        subscription = reloadSubscription();

        Instant olderEnd = Instant.now().plus(10, ChronoUnit.DAYS);
        var staleSnapshot = new RazorpaySubscriptionGateway.RazorpaySubscriptionSnapshot(
                "sub_stale", "active", user.getId(), Instant.now(), olderEnd, false);
        boolean applied = lifecycleService.applyProviderSnapshotIfNewer(user, subscription, staleSnapshot);
        assertThat(applied).isFalse();

        subscription = reloadSubscription();
        assertThat(subscription.getCurrentPeriodEnd()).isEqualTo(newerEnd);
        assertThat(lifecycleService.isPremiumEntitled(subscription)).isTrue();
    }

    @Test
    void expiredPeriodIsNotEntitled() {
        subscription.setType(SubscriptionType.PREMIUM);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setActive(true);
        subscription.setCurrentPeriodEnd(Instant.now().minus(1, ChronoUnit.DAYS));
        subscriptionRepository.save(subscription);
        assertThat(lifecycleService.isPremiumEntitled(subscription)).isFalse();
    }

    private void assertHasRole(RoleName role) {
        assertThat(user.getUserRoles().stream().anyMatch(ur -> ur.getRole().getName() == role)).isTrue();
    }

    private void assertNoRole(RoleName role) {
        assertThat(user.getUserRoles().stream().noneMatch(ur -> ur.getRole().getName() == role)).isTrue();
    }
}
