package com.explorenext.booking.finance.webhooks;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.audit.FinanceAuditService;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.entity.FinanceWebhookEvent;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.repository.FinanceWebhookEventRepository;
import com.explorenext.booking.finance.spi.PaymentProvider;
import com.explorenext.booking.finance.spi.PaymentProviderRegistry;
import com.explorenext.booking.finance.spi.WebhookParseResult;
import com.explorenext.booking.platform.service.CancellationRefundService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookService {
    private final PaymentProviderRegistry providerRegistry;
    private final FinanceWebhookEventRepository webhookRepository;
    private final PaymentService paymentService;
    private final FinanceAuditService auditService;
    private final AppProperties appProperties;
    private final ObjectProvider<CancellationRefundService> cancellationRefundService;

    @Transactional
    public void handleWebhook(PaymentProviderType provider, String payload, String signature) {
        PaymentProvider gateway = providerRegistry.getByType(provider);
        String secret = resolveWebhookSecret(provider);
        boolean verified = gateway.verifyWebhookSignature(payload, signature, secret);
        WebhookParseResult parsed = gateway.parseWebhook(payload);

        if (parsed.eventId() == null || parsed.eventId().isBlank()) {
            throw new BookingException("Webhook missing event id", HttpStatus.BAD_REQUEST);
        }

        // Idempotent: duplicate deliveries are acknowledged without reprocessing
        if (webhookRepository.existsByProviderAndEventIdAndDeletedFalse(provider, parsed.eventId())) {
            log.debug("Ignoring duplicate webhook {} / {}", provider, parsed.eventId());
            return;
        }

        FinanceWebhookEvent event = FinanceWebhookEvent.builder()
                .provider(provider)
                .eventId(parsed.eventId())
                .eventType(parsed.eventType() != null ? parsed.eventType() : "unknown")
                .payloadJson(payload)
                .signature(signature)
                .verified(verified)
                .processed(false)
                .build();
        event = webhookRepository.save(event);

        auditService.log(null, "WEBHOOK", "WEBHOOK_RECEIVED", "FinanceWebhookEvent", event.getId(),
                Map.of("provider", provider.name(),
                        "eventType", String.valueOf(parsed.eventType()),
                        "eventId", parsed.eventId(),
                        "verified", verified));

        if (!verified) {
            event.setErrorMessage("Signature verification failed");
            event.setRetryCount(event.getRetryCount() + 1);
            webhookRepository.save(event);
            throw new BookingException("Invalid webhook signature", HttpStatus.UNAUTHORIZED);
        }

        try {
            applyEvent(provider, parsed);
            event.setProcessed(true);
            event.setProcessedAt(Instant.now());
            webhookRepository.save(event);
        } catch (BookingException ex) {
            event.setRetryCount(event.getRetryCount() + 1);
            event.setErrorMessage(ex.getMessage());
            webhookRepository.save(event);
            throw ex;
        } catch (Exception ex) {
            event.setRetryCount(event.getRetryCount() + 1);
            event.setErrorMessage(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
            webhookRepository.save(event);
            throw ex;
        }
    }

    private void applyEvent(PaymentProviderType provider, WebhookParseResult parsed) {
        String eventType = parsed.eventType() != null ? parsed.eventType() : "";
        FinancePayment payment = resolvePayment(provider, parsed);
        if (payment == null) {
            log.warn("No finance payment for webhook {} / payment={} order={}",
                    eventType, parsed.providerPaymentId(), parsed.providerOrderId());
            return;
        }

        switch (eventType) {
            case "payment.authorized" -> {
                if (payment.getStatus() == FinancePaymentStatus.PENDING) {
                    payment.setStatus(FinancePaymentStatus.AUTHORIZED);
                    payment.setAuthorizedAt(Instant.now());
                    if (parsed.providerPaymentId() != null) {
                        payment.setProviderPaymentId(parsed.providerPaymentId());
                    }
                    // Auto-capture path: capture immediately when authorized
                    PaymentProvider gateway = providerRegistry.getByType(provider);
                    gateway.capturePayment(payment.getProviderPaymentId(), payment.getAmount());
                    paymentService.completeCapture(payment, payment.getProviderPaymentId(), payment.getPaymentMethod());
                }
            }
            case "payment.captured", "order.paid" -> paymentService.completeCapture(
                    payment, parsed.providerPaymentId(), payment.getPaymentMethod());
            case "payment.failed" -> paymentService.markFailed(payment, "Provider reported payment.failed");
            case "refund.created", "refund.processed" -> {
                paymentService.applyRefundFromWebhook(payment, parsed.amount(), parsed.providerRefundId());
                cancellationRefundService.getObject()
                        .onProviderRefundConfirmed(parsed.providerRefundId(), parsed.amount());
            }
            case "refund.failed" -> {
                auditService.log(payment.getUserId(), "WEBHOOK", "REFUND_FAILED",
                        "FinancePayment", payment.getId(),
                        Map.of("providerRefundId", String.valueOf(parsed.providerRefundId())));
                cancellationRefundService.getObject()
                        .onProviderRefundFailed(parsed.providerRefundId(), "Provider refund failed");
            }
            default -> {
                String status = parsed.status() != null ? parsed.status().toUpperCase() : "";
                switch (status) {
                    case "CAPTURED", "SUCCEEDED", "PAID" -> paymentService.completeCapture(
                            payment, parsed.providerPaymentId(), payment.getPaymentMethod());
                    case "AUTHORIZED" -> {
                        if (payment.getStatus() == FinancePaymentStatus.PENDING) {
                            payment.setStatus(FinancePaymentStatus.AUTHORIZED);
                            payment.setAuthorizedAt(Instant.now());
                            if (parsed.providerPaymentId() != null) {
                                payment.setProviderPaymentId(parsed.providerPaymentId());
                            }
                        }
                    }
                    case "FAILED" -> paymentService.markFailed(payment, "Provider status FAILED");
                    case "REFUNDED" -> {
                        paymentService.applyRefundFromWebhook(
                                payment, parsed.amount(), parsed.providerRefundId());
                        cancellationRefundService.getObject()
                                .onProviderRefundConfirmed(parsed.providerRefundId(), parsed.amount());
                    }
                    default -> log.debug("Unhandled webhook status {} for event {}", status, eventType);
                }
            }
        }
    }

    private FinancePayment resolvePayment(PaymentProviderType provider, WebhookParseResult parsed) {
        FinancePayment payment = null;
        if (parsed.providerPaymentId() != null) {
            payment = paymentService.findByProviderPaymentId(provider, parsed.providerPaymentId());
        }
        if (payment == null && parsed.providerOrderId() != null) {
            payment = paymentService.findByProviderOrderId(provider, parsed.providerOrderId());
        }
        return payment;
    }

    private String resolveWebhookSecret(PaymentProviderType provider) {
        if (provider == PaymentProviderType.RAZORPAY) {
            return appProperties.getPayment().getRazorpay().getWebhookSecret();
        }
        if (provider == PaymentProviderType.MOCK) {
            return "mock-secret";
        }
        return "";
    }
}
