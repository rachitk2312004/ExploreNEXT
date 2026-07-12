package com.explorenext.auth.subscription;

import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.SubscriptionStatus;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.notification.NotificationPublisher;
import com.explorenext.auth.repository.RoleRepository;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class SubscriptionLifecycleServiceTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private NotificationPublisher notificationPublisher;

    private SubscriptionLifecycleService lifecycleService;

    @BeforeEach
    void setUp() {
        lifecycleService = new SubscriptionLifecycleService(
                subscriptionRepository, userRepository, roleRepository, notificationPublisher);
    }

    @Test
    void activePremiumWithinPeriodIsEntitled() {
        Subscription sub = Subscription.builder()
                .type(SubscriptionType.PREMIUM)
                .active(true)
                .status(SubscriptionStatus.ACTIVE)
                .currentPeriodEnd(Instant.now().plus(10, ChronoUnit.DAYS))
                .build();
        assertTrue(lifecycleService.isPremiumEntitled(sub));
    }

    @Test
    void cancelAtPeriodEndStillEntitledUntilPeriodEnds() {
        Subscription sub = Subscription.builder()
                .type(SubscriptionType.PREMIUM)
                .active(true)
                .status(SubscriptionStatus.CANCEL_AT_PERIOD_END)
                .cancelAtPeriodEnd(true)
                .currentPeriodEnd(Instant.now().plus(5, ChronoUnit.DAYS))
                .build();
        assertTrue(lifecycleService.isPremiumEntitled(sub));
    }

    @Test
    void expiredPeriodIsNotEntitled() {
        Subscription sub = Subscription.builder()
                .type(SubscriptionType.PREMIUM)
                .active(true)
                .status(SubscriptionStatus.ACTIVE)
                .currentPeriodEnd(Instant.now().minus(1, ChronoUnit.DAYS))
                .build();
        assertFalse(lifecycleService.isPremiumEntitled(sub));
    }

    @Test
    void freePlanIsNotEntitled() {
        Subscription sub = Subscription.builder()
                .type(SubscriptionType.FREE)
                .active(true)
                .status(SubscriptionStatus.FREE)
                .build();
        assertFalse(lifecycleService.isPremiumEntitled(sub));
    }
}
