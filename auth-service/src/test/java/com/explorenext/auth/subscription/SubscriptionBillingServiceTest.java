package com.explorenext.auth.subscription;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.dto.request.VerifySubscriptionPaymentRequest;
import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.SubscriptionStatus;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.mapper.UserMapper;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionBillingServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private RazorpaySubscriptionGateway razorpayGateway;
    @Mock
    private SubscriptionLifecycleService lifecycleService;
    @Mock
    private UserMapper userMapper;
    @Mock
    private AppProperties appProperties;

    @InjectMocks
    private SubscriptionBillingService billingService;

    private UUID userId;
    private User user;
    private Subscription subscription;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        user = User.builder().email("test@example.com").fullName("Test User").build();
        user.setId(userId);
        subscription = Subscription.builder()
                .user(user)
                .type(SubscriptionType.FREE)
                .status(SubscriptionStatus.FREE)
                .active(true)
                .build();
        user.setSubscription(subscription);

        AppProperties.RazorpayProperties rzp = new AppProperties.RazorpayProperties();
        rzp.setKeyId("rzp_test");
        rzp.setKeySecret("secret");
        rzp.setPlanId("plan_test");
        when(appProperties.getRazorpay()).thenReturn(rzp);
    }

    private AppProperties.RazorpayProperties razorpayConfig() {
        AppProperties.RazorpayProperties rzp = new AppProperties.RazorpayProperties();
        rzp.setKeyId("rzp_test");
        rzp.setKeySecret("secret");
        rzp.setPlanId("plan_test");
        return rzp;
    }

    @Test
    void verifyRejectsInvalidSignature() {
        when(appProperties.getRazorpay()).thenReturn(razorpayConfig());
        when(userRepository.findByIdWithRoles(userId)).thenReturn(Optional.of(user));
        when(subscriptionRepository.findByUserAndDeletedFalse(user)).thenReturn(Optional.of(subscription));
        when(razorpayGateway.verifySubscriptionPaymentSignature("pay_x", "sub_x", "bad")).thenReturn(false);

        VerifySubscriptionPaymentRequest req = new VerifySubscriptionPaymentRequest();
        req.setRazorpayPaymentId("pay_x");
        req.setRazorpaySubscriptionId("sub_x");
        req.setRazorpaySignature("bad");

        assertThrows(AuthException.class, () -> billingService.verifyCheckoutPayment(userId, req));
        verify(lifecycleService, never()).activateFromVerifiedPayment(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyBoolean(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void verifyActivatesOnValidSignature() {
        when(appProperties.getRazorpay()).thenReturn(razorpayConfig());
        when(userRepository.findByIdWithRoles(userId)).thenReturn(Optional.of(user));
        when(subscriptionRepository.findByUserAndDeletedFalse(user)).thenReturn(Optional.of(subscription));
        when(razorpayGateway.verifySubscriptionPaymentSignature("pay_ok", "sub_ok", "sig")).thenReturn(true);
        when(lifecycleService.isPremiumEntitled(subscription)).thenReturn(false);

        Instant end = Instant.now().plus(30, ChronoUnit.DAYS);
        var snapshot = new RazorpaySubscriptionGateway.RazorpaySubscriptionSnapshot(
                "sub_ok", "active", userId, Instant.now(), end, false);
        when(razorpayGateway.fetchSubscription("sub_ok")).thenReturn(snapshot);

        VerifySubscriptionPaymentRequest req = new VerifySubscriptionPaymentRequest();
        req.setRazorpayPaymentId("pay_ok");
        req.setRazorpaySubscriptionId("sub_ok");
        req.setRazorpaySignature("sig");

        billingService.verifyCheckoutPayment(userId, req);

        verify(lifecycleService).activateFromVerifiedPayment(
                user, subscription, "sub_ok", "pay_ok", "plan_test", snapshot.currentPeriodStart(), end, false, "active");
    }

    @Test
    void checkoutRejectedWhenAlreadyEntitled() {
        when(razorpayGateway.isConfigured()).thenReturn(true);
        when(userRepository.findByIdWithRoles(userId)).thenReturn(Optional.of(user));
        when(subscriptionRepository.findByUserAndDeletedFalse(user)).thenReturn(Optional.of(subscription));
        when(lifecycleService.isPremiumEntitled(subscription)).thenReturn(true);

        assertThrows(AuthException.class, () -> billingService.createCheckout(userId));
    }
}
