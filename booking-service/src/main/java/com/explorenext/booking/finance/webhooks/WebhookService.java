package com.explorenext.booking.finance.webhooks;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.entity.FinanceWebhookEvent;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.order.OrderService;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.finance.repository.FinanceWebhookEventRepository;
import com.explorenext.booking.finance.settlement.SettlementService;
import com.explorenext.booking.finance.spi.PaymentProvider;
import com.explorenext.booking.finance.spi.PaymentProviderRegistry;
import com.explorenext.booking.finance.spi.WebhookParseResult;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class WebhookService {
    private final PaymentProviderRegistry providerRegistry;
    private final FinanceWebhookEventRepository webhookRepository;
    private final FinancePaymentRepository paymentRepository;
    private final OrderService orderService;
    private final SettlementService settlementService;

    @Transactional
    public void handleWebhook(PaymentProviderType provider, String payload, String signature) {
        PaymentProvider gateway = providerRegistry.getByType(provider);
        boolean verified = gateway.verifyWebhookSignature(payload, signature, "");
        WebhookParseResult parsed = gateway.parseWebhook(payload);

        if (parsed.eventId() == null) {
            throw new BookingException("Webhook missing event id", HttpStatus.BAD_REQUEST);
        }
        if (webhookRepository.existsByProviderAndEventIdAndDeletedFalse(provider, parsed.eventId())) {
            return;
        }

        FinanceWebhookEvent event = FinanceWebhookEvent.builder()
                .provider(provider)
                .eventId(parsed.eventId())
                .eventType(parsed.eventType())
                .payloadJson(payload)
                .signature(signature)
                .verified(verified)
                .processed(false)
                .build();
        event = webhookRepository.save(event);

        if (!verified) {
            event.setErrorMessage("Signature verification failed");
            event.setRetryCount(event.getRetryCount() + 1);
            webhookRepository.save(event);
            throw new BookingException("Invalid webhook signature", HttpStatus.UNAUTHORIZED);
        }

        try {
            applyPaymentUpdate(provider, parsed);
            event.setProcessed(true);
            event.setProcessedAt(Instant.now());
            webhookRepository.save(event);
        } catch (Exception ex) {
            event.setRetryCount(event.getRetryCount() + 1);
            event.setErrorMessage(ex.getMessage());
            webhookRepository.save(event);
            throw ex;
        }
    }

    private void applyPaymentUpdate(PaymentProviderType provider, WebhookParseResult parsed) {
        if (parsed.providerPaymentId() == null) {
            return;
        }
        FinancePayment payment = paymentRepository
                .findByProviderAndProviderPaymentIdAndDeletedFalse(provider, parsed.providerPaymentId())
                .orElse(null);
        if (payment == null) {
            return;
        }

        String status = parsed.status() != null ? parsed.status().toUpperCase() : "";
        switch (status) {
            case "CAPTURED", "SUCCEEDED", "PAID" -> {
                if (payment.getStatus() != FinancePaymentStatus.CAPTURED) {
                    payment.setStatus(FinancePaymentStatus.CAPTURED);
                    payment.setCapturedAt(Instant.now());
                    paymentRepository.save(payment);
                    orderService.markPaid(payment.getOrderId());
                    settlementService.scheduleFromPayment(payment);
                }
            }
            case "FAILED" -> {
                payment.setStatus(FinancePaymentStatus.FAILED);
                payment.setFailedAt(Instant.now());
                paymentRepository.save(payment);
            }
            case "REFUNDED" -> payment.setStatus(FinancePaymentStatus.REFUNDED);
            default -> { }
        }
    }
}
