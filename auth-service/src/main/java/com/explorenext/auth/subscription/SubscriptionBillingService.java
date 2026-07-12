package com.explorenext.auth.subscription;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.dto.request.VerifySubscriptionPaymentRequest;
import com.explorenext.auth.dto.response.SubscriptionCheckoutResponse;
import com.explorenext.auth.dto.response.SubscriptionDetailResponse;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.SubscriptionStatus;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.mapper.UserMapper;
import com.explorenext.auth.repository.SubscriptionRepository;
import com.explorenext.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionBillingService {

    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final RazorpaySubscriptionGateway razorpayGateway;
    private final SubscriptionLifecycleService lifecycleService;
    private final UserMapper userMapper;
    private final AppProperties appProperties;

    @Transactional(readOnly = true)
    public SubscriptionDetailResponse getDetail(UUID userId) {
        User user = loadUser(userId);
        Subscription subscription = ensureSubscription(user);
        AppProperties.RazorpayProperties cfg = appProperties.getRazorpay();
        return toDetail(subscription, cfg, lifecycleService.isPremiumEntitled(subscription));
    }

    @Transactional
    public SubscriptionCheckoutResponse createCheckout(UUID userId) {
        if (!razorpayGateway.isConfigured()) {
            throw new AuthException("Premium billing is not configured", ErrorCode.PAYMENT_ERROR, HttpStatus.SERVICE_UNAVAILABLE);
        }
        User user = loadUser(userId);
        Subscription subscription = ensureSubscription(user);

        if (lifecycleService.isPremiumEntitled(subscription)) {
            throw new AuthException("You already have an active Premium subscription",
                    ErrorCode.BAD_REQUEST, HttpStatus.CONFLICT);
        }

        String razorpaySubId = subscription.getPendingCheckoutSubscriptionId();
        if (razorpaySubId == null || razorpaySubId.isBlank()
                || subscription.getStatus() != SubscriptionStatus.PENDING) {
            razorpaySubId = razorpayGateway.createSubscription(userId, user.getEmail());
            lifecycleService.markCheckoutPending(subscription, razorpaySubId, appProperties.getRazorpay().getPlanId());
            log.info("subscription_checkout=created userId={} razorpaySubId={}", userId, maskId(razorpaySubId));
        } else {
            log.info("subscription_checkout=reused userId={} razorpaySubId={}", userId, maskId(razorpaySubId));
        }

        AppProperties.RazorpayProperties cfg = appProperties.getRazorpay();
        return SubscriptionCheckoutResponse.builder()
                .checkoutKey(cfg.getKeyId())
                .subscriptionId(razorpaySubId)
                .amountPaise(cfg.getPlanAmountPaise())
                .currency(cfg.getCurrency())
                .planName(cfg.getPlanName())
                .userEmail(user.getEmail())
                .userName(user.getFullName())
                .build();
    }

    @Transactional
    public UserResponse verifyCheckoutPayment(UUID userId, VerifySubscriptionPaymentRequest request) {
        User user = loadUser(userId);
        Subscription subscription = ensureSubscription(user);

        if (!razorpayGateway.verifySubscriptionPaymentSignature(
                request.getRazorpayPaymentId(),
                request.getRazorpaySubscriptionId(),
                request.getRazorpaySignature())) {
            log.warn("subscription_checkout=verify_failed userId={} reason=invalid_signature", userId);
            throw new AuthException("Invalid payment signature", ErrorCode.PAYMENT_ERROR, HttpStatus.UNAUTHORIZED);
        }

        if (request.getRazorpayPaymentId().equals(subscription.getLastRazorpayPaymentId())
                && lifecycleService.isPremiumEntitled(subscription)) {
            return userMapper.toResponse(user);
        }

        RazorpaySubscriptionGateway.RazorpaySubscriptionSnapshot snapshot =
                razorpayGateway.fetchSubscription(request.getRazorpaySubscriptionId());

        assertSubscriptionOwnership(userId, subscription, snapshot, request.getRazorpaySubscriptionId());

        String status = snapshot.providerStatus() != null ? snapshot.providerStatus().toLowerCase() : "";
        if (!status.equals("active") && !status.equals("authenticated")) {
            throw new AuthException("Subscription payment is not active yet", ErrorCode.PAYMENT_ERROR, HttpStatus.BAD_REQUEST);
        }

        lifecycleService.activateFromVerifiedPayment(
                user,
                subscription,
                snapshot.subscriptionId(),
                request.getRazorpayPaymentId(),
                appProperties.getRazorpay().getPlanId(),
                snapshot.currentPeriodStart(),
                snapshot.currentPeriodEnd(),
                snapshot.cancelAtPeriodEnd(),
                snapshot.providerStatus());

        log.info("subscription_checkout=verified userId={} razorpaySubId={}",
                userId, snapshot.subscriptionId() != null && snapshot.subscriptionId().length() > 4
                        ? snapshot.subscriptionId().substring(0, 4) + "****" : "****");
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse cancelSubscription(UUID userId) {
        User user = loadUser(userId);
        Subscription subscription = subscriptionRepository.findByUserAndDeletedFalse(user)
                .orElseThrow(() -> new AuthException("Subscription not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));

        if (subscription.getExternalSubscriptionId() == null || subscription.getExternalSubscriptionId().isBlank()) {
            throw new AuthException("No active paid subscription to cancel", ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST);
        }

        if (subscription.getStatus() == SubscriptionStatus.CANCEL_AT_PERIOD_END && subscription.isCancelAtPeriodEnd()) {
            log.info("subscription_cancel=already_scheduled userId={}", userId);
            return userMapper.toResponse(user);
        }

        razorpayGateway.cancelAtPeriodEnd(subscription.getExternalSubscriptionId());
        lifecycleService.scheduleCancellationAtPeriodEnd(user, subscription);
        log.info("subscription_cancel=requested userId={}", userId);
        return userMapper.toResponse(user);
    }

    private static String maskId(String id) {
        if (id == null || id.length() < 8) {
            return "****";
        }
        return id.substring(0, 4) + "****";
    }

    private void assertSubscriptionOwnership(
            UUID userId,
            Subscription subscription,
            RazorpaySubscriptionGateway.RazorpaySubscriptionSnapshot snapshot,
            String requestedSubId) {
        if (snapshot.userId() != null && !snapshot.userId().equals(userId)) {
            throw new AuthException("Subscription does not belong to this account",
                    ErrorCode.AUTHORIZATION_ERROR, HttpStatus.FORBIDDEN);
        }
        String pending = subscription.getPendingCheckoutSubscriptionId();
        String external = subscription.getExternalSubscriptionId();
        boolean matchesPending = pending != null && pending.equals(requestedSubId);
        boolean matchesExternal = external != null && external.equals(requestedSubId);
        if (!matchesPending && !matchesExternal && snapshot.userId() == null) {
            throw new AuthException("Subscription does not belong to this account",
                    ErrorCode.AUTHORIZATION_ERROR, HttpStatus.FORBIDDEN);
        }
    }

    private User loadUser(UUID userId) {
        return userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
    }

    private Subscription ensureSubscription(User user) {
        return subscriptionRepository.findByUserAndDeletedFalse(user)
                .orElseGet(() -> {
                    Subscription s = Subscription.builder()
                            .user(user)
                            .type(SubscriptionType.FREE)
                            .status(SubscriptionStatus.FREE)
                            .active(true)
                            .build();
                    user.setSubscription(s);
                    return subscriptionRepository.save(s);
                });
    }

    private SubscriptionDetailResponse toDetail(Subscription subscription, AppProperties.RazorpayProperties cfg, boolean entitled) {
        return SubscriptionDetailResponse.builder()
                .planType(subscription.getType())
                .status(subscription.getStatus())
                .entitled(entitled)
                .active(subscription.isActive())
                .paymentProvider(subscription.getPaymentProvider())
                .razorpaySubscriptionId(subscription.getExternalSubscriptionId())
                .planName(cfg.getPlanName())
                .priceAmountPaise(cfg.getPlanAmountPaise())
                .currency(cfg.getCurrency())
                .currentPeriodStart(subscription.getCurrentPeriodStart())
                .currentPeriodEnd(subscription.getCurrentPeriodEnd())
                .cancelAtPeriodEnd(subscription.isCancelAtPeriodEnd())
                .startDate(subscription.getStartDate())
                .expiryDate(subscription.getExpiryDate())
                .build();
    }
}
