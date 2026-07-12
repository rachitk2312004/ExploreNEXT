package com.explorenext.auth.subscription;

import com.explorenext.auth.entity.SubscriptionWebhookEvent;
import com.explorenext.auth.enums.WebhookProcessingState;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.SubscriptionWebhookEventRepository;
import com.explorenext.auth.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionWebhookServiceTest {

    @Mock
    private RazorpaySubscriptionGateway razorpayGateway;
    @Mock
    private SubscriptionWebhookEventRepository webhookEventRepository;
    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SubscriptionLifecycleService lifecycleService;

    @InjectMocks
    private SubscriptionWebhookService webhookService;

    @Test
    void rejectsInvalidWebhookSignature() {
        when(razorpayGateway.verifyWebhookSignature("{}", "bad-sig")).thenReturn(false);

        assertEquals(SubscriptionWebhookService.HandleResult.INVALID_SIGNATURE,
                webhookService.handle("{}", "bad-sig"));

        verify(webhookEventRepository, never()).save(any());
    }

    @Test
    void ignoresDuplicateProcessedWebhookEvents() {
        when(razorpayGateway.verifyWebhookSignature("{}", "good")).thenReturn(true);
        when(razorpayGateway.parseWebhook("{}")).thenReturn(
                new RazorpaySubscriptionGateway.ParsedWebhookEvent("evt_dup", "subscription.charged", "sub_1", null, null));
        when(webhookEventRepository.findByEventIdAndDeletedFalse("evt_dup")).thenReturn(Optional.of(
                SubscriptionWebhookEvent.builder()
                        .eventId("evt_dup")
                        .processingState(WebhookProcessingState.PROCESSED)
                        .build()));

        assertEquals(SubscriptionWebhookService.HandleResult.ACCEPTED, webhookService.handle("{}", "good"));

        verify(webhookEventRepository, never()).save(any());
    }

    @Test
    void rejectsMalformedWebhookPayload() {
        when(razorpayGateway.verifyWebhookSignature("bad", "good")).thenReturn(true);
        when(razorpayGateway.parseWebhook("bad")).thenThrow(
                new AuthException("Invalid", ErrorCode.PAYMENT_ERROR, HttpStatus.BAD_REQUEST));

        assertEquals(SubscriptionWebhookService.HandleResult.MALFORMED_PAYLOAD,
                webhookService.handle("bad", "good"));

        verify(webhookEventRepository, never()).save(any());
    }

    @Test
    void paymentFailed_appliesPastDueViaLifecycle() {
        UUID userId = UUID.randomUUID();
        var user = new com.explorenext.auth.entity.User();
        user.setId(userId);
        var subscription = new com.explorenext.auth.entity.Subscription();
        subscription.setUser(user);
        subscription.setExternalSubscriptionId("sub_ABC123");

        when(razorpayGateway.verifyWebhookSignature(any(), any())).thenReturn(true);
        when(razorpayGateway.parseWebhook(any())).thenReturn(
                new RazorpaySubscriptionGateway.ParsedWebhookEvent(
                        "evt_pf_1", "payment.failed", "sub_ABC123", userId, null));
        when(webhookEventRepository.findByEventIdAndDeletedFalse("evt_pf_1"))
                .thenReturn(Optional.empty())
                .thenAnswer(inv -> Optional.of(SubscriptionWebhookEvent.builder()
                        .eventId("evt_pf_1")
                        .eventType("payment.failed")
                        .processingState(WebhookProcessingState.PROCESSING)
                        .build()));
        when(webhookEventRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(webhookEventRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(subscriptionRepository.findByExternalSubscriptionIdAndDeletedFalse("sub_ABC123"))
                .thenReturn(Optional.of(subscription));
        when(subscriptionRepository.findByPendingCheckoutSubscriptionIdAndDeletedFalse("sub_ABC123"))
                .thenReturn(Optional.empty());

        assertEquals(SubscriptionWebhookService.HandleResult.ACCEPTED,
                webhookService.handle("{\"event\":\"payment.failed\"}", "sig"));

        verify(lifecycleService).handlePaymentFailed(user, subscription);
        verify(razorpayGateway, never()).fetchSubscription(any());
    }

    @Test
    void paymentFailed_missingSubscription_doesNotRevokeWrongUser() {
        when(razorpayGateway.verifyWebhookSignature(any(), any())).thenReturn(true);
        when(razorpayGateway.parseWebhook(any())).thenReturn(
                new RazorpaySubscriptionGateway.ParsedWebhookEvent(
                        "evt_pf_orphan", "payment.failed", null, UUID.randomUUID(), null));
        when(webhookEventRepository.findByEventIdAndDeletedFalse("evt_pf_orphan"))
                .thenReturn(Optional.empty())
                .thenAnswer(inv -> Optional.of(SubscriptionWebhookEvent.builder()
                        .eventId("evt_pf_orphan")
                        .eventType("payment.failed")
                        .processingState(WebhookProcessingState.PROCESSING)
                        .build()));
        when(webhookEventRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(webhookEventRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(SubscriptionWebhookService.HandleResult.ACCEPTED,
                webhookService.handle("{}", "sig"));

        verify(lifecycleService, never()).handlePaymentFailed(any(), any());
    }
}
