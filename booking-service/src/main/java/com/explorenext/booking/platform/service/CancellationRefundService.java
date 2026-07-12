package com.explorenext.booking.platform.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.order.OrderService;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.spi.RefundResult;
import com.explorenext.booking.platform.dto.CancellationResult;
import com.explorenext.booking.platform.dto.RefundResponse;
import com.explorenext.booking.platform.entity.PlatformRefund;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.enums.RefundPolicyType;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.enums.RefundType;
import com.explorenext.booking.platform.repository.PlatformRefundRepository;
import com.explorenext.booking.platform.spi.BookingCancellationHandler;
import com.explorenext.booking.platform.spi.BookingCancellationRegistry;
import com.explorenext.booking.platform.spi.RefundSourceRegistry;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Single cancel + refund orchestration for all booking verticals.
 * Verticals only release inventory; this service owns money movement.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CancellationRefundService {

    private static final List<RefundStatus> IN_FLIGHT = List.of(
            RefundStatus.PENDING, RefundStatus.PROCESSING, RefundStatus.REQUESTED, RefundStatus.APPROVED,
            RefundStatus.REFUNDED, RefundStatus.PARTIALLY_REFUNDED, RefundStatus.COMPLETED,
            RefundStatus.NOT_REQUIRED, RefundStatus.FAILED, RefundStatus.MANUAL_REVIEW);

    private final BookingCancellationRegistry cancellationRegistry;
    private final RefundSourceRegistry sourceRegistry;
    private final PlatformRefundRepository refundRepository;
    private final FinanceOrderRepository orderRepository;
    private final PaymentService paymentService;
    private final OrderService orderService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;
    private final AppProperties appProperties;
    private final RefundAuthorization refundAuthorization;

    @Transactional(readOnly = true)
    public RefundSourceResolver.RefundQuote preview(PlatformEntityType type, UUID bookingId, UUID actorUserId) {
        RefundSourceResolver.RefundQuote quote = sourceRegistry.quote(type, bookingId);
        refundAuthorization.assertCanAccessQuote(quote, actorUserId);
        return quote;
    }

    @Transactional
    public CancellationResult cancelAsGuest(PlatformEntityType type, UUID bookingId, UUID guestUserId, String reason) {
        RefundSourceResolver.RefundQuote quote = sourceRegistry.quote(type, bookingId);
        if (!quote.userId().equals(guestUserId)) {
            throw new BookingException("You can only cancel your own bookings", HttpStatus.FORBIDDEN);
        }
        return cancelAndRefund(type, bookingId, guestUserId, BookingCancellationHandler.CancellationActor.GUEST,
                reason, RefundPolicyType.GUEST_CANCELLATION);
    }

    @Transactional
    public CancellationResult cancelAsPartner(PlatformEntityType type, UUID bookingId, UUID partnerUserId,
                                              String reason) {
        return cancelAndRefund(type, bookingId, partnerUserId, BookingCancellationHandler.CancellationActor.PARTNER,
                reason, RefundPolicyType.PARTNER_COMPENSATION);
    }

    /**
     * Isolated transaction for batch trip cancellation — one booking failure must not roll back others.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CancellationResult cancelAsPartnerIsolated(PlatformEntityType type, UUID bookingId, UUID partnerUserId,
                                                      String reason, RefundPolicyType policyType) {
        return cancelAndRefund(type, bookingId, partnerUserId, BookingCancellationHandler.CancellationActor.PARTNER,
                reason, policyType);
    }

    @Transactional
    public CancellationResult cancelAndRefund(PlatformEntityType type, UUID bookingId, UUID actorUserId,
                                              BookingCancellationHandler.CancellationActor actor, String reason) {
        RefundPolicyType policyType = isCompensationActor(actor)
                ? RefundPolicyType.PARTNER_COMPENSATION
                : RefundPolicyType.GUEST_CANCELLATION;
        return cancelAndRefund(type, bookingId, actorUserId, actor, reason, policyType);
    }

    @Transactional
    public CancellationResult cancelAndRefund(PlatformEntityType type, UUID bookingId, UUID actorUserId,
                                              BookingCancellationHandler.CancellationActor actor, String reason,
                                              RefundPolicyType policyType) {
        String idempotencyKey = "cancel-refund-" + type.name().toLowerCase(Locale.ROOT) + "-" + bookingId;

        PlatformRefund existing = refundRepository.findByIdempotencyKeyAndDeletedFalse(idempotencyKey).orElse(null);
        if (existing == null) {
            existing = refundRepository
                    .findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(type, bookingId)
                    .orElse(null);
        }
        if (existing != null && isTerminalOrInFlight(existing.getStatus())) {
            cancellationRegistry.require(type).cancel(bookingId, actorUserId, actor, reason);
            return toCancellationResult(existing, false, true);
        }

        RefundSourceResolver.RefundQuote quote = sourceRegistry.quote(type, bookingId);
        boolean cancelledNow = cancellationRegistry.require(type).cancel(bookingId, actorUserId, actor, reason);

        FinanceOrder order = orderRepository.findByEntityTypeAndBookingIdAndDeletedFalse(type, bookingId).orElse(null);
        FinancePayment captured = order != null ? paymentService.findCapturedForOrder(order.getId()) : null;

        BigDecimal paid = captured != null ? captured.getAmount() : BigDecimal.ZERO;
        BigDecimal remaining = captured != null
                ? captured.getAmount().subtract(captured.getRefundedAmount()).max(BigDecimal.ZERO)
                : BigDecimal.ZERO;

        RefundPolicyType effectivePolicy = policyType != null ? policyType : RefundPolicyType.GUEST_CANCELLATION;
        BigDecimal policyRefundable;
        String policyNote;
        if (captured == null) {
            effectivePolicy = RefundPolicyType.NOT_APPLICABLE;
            policyRefundable = BigDecimal.ZERO;
            policyNote = "No captured payment — cancellation only.";
        } else if (isCompensationPolicy(effectivePolicy)
                && appProperties.getRefund().isPartnerFullCompensation()) {
            policyRefundable = remaining;
            policyNote = effectivePolicy == RefundPolicyType.TRIP_CANCELLATION
                    ? "Trip cancelled by operator — full refund of captured payment."
                    : "Partner/operator cancellation — full refund of captured payment.";
        } else {
            effectivePolicy = RefundPolicyType.GUEST_CANCELLATION;
            BigDecimal guestAmount = quote.refundableAmount() == null ? BigDecimal.ZERO : quote.refundableAmount();
            policyRefundable = guestAmount.min(remaining).max(BigDecimal.ZERO);
            policyNote = quote.policyNote();
            paid = captured.getAmount();
        }
        if (captured != null) {
            paid = captured.getAmount();
        }

        if (captured == null || policyRefundable.compareTo(BigDecimal.ZERO) <= 0) {
            if (order != null && captured == null) {
                orderService.markCancelled(order.getId());
            }
            PlatformRefund none = PlatformRefund.builder()
                    .entityType(type)
                    .bookingId(bookingId)
                    .userId(quote.userId())
                    .partnerId(quote.partnerId())
                    .currency(quote.currency())
                    .paidAmount(paid)
                    .requestedAmount(BigDecimal.ZERO)
                    .approvedAmount(BigDecimal.ZERO)
                    .type(RefundType.FULL)
                    .status(RefundStatus.NOT_REQUIRED)
                    .reason(reason)
                    .policyNote(policyNote)
                    .policySnapshotJson(snapshot(quote, policyRefundable, paid, effectivePolicy, actor))
                    .requestedBy(actorUserId)
                    .idempotencyKey(idempotencyKey)
                    .processedAt(Instant.now())
                    .autoDisbursed(false)
                    .cancellationActor(actor.name())
                    .policyType(effectivePolicy.name())
                    .build();
            none = refundRepository.save(none);
            notifyCancelled(quote.userId(), bookingId, none);
            return toCancellationResult(none, cancelledNow, !cancelledNow);
        }

        PlatformRefund refund = PlatformRefund.builder()
                .entityType(type)
                .bookingId(bookingId)
                .userId(quote.userId())
                .partnerId(quote.partnerId())
                .currency(quote.currency() != null ? quote.currency() : captured.getCurrency())
                .paidAmount(paid)
                .requestedAmount(policyRefundable)
                .approvedAmount(policyRefundable)
                .type(classify(policyRefundable, paid))
                .status(RefundStatus.PROCESSING)
                .reason(reason)
                .policyNote(policyNote)
                .policySnapshotJson(snapshot(quote, policyRefundable, paid, effectivePolicy, actor))
                .requestedBy(actorUserId)
                .idempotencyKey(idempotencyKey)
                .autoDisbursed(true)
                .financePaymentId(captured.getId())
                .cancellationActor(actor.name())
                .policyType(effectivePolicy.name())
                .build();
        refund = refundRepository.save(refund);

        try {
            RefundResult result = paymentService.processRefundWithResult(
                    captured.getId(), policyRefundable, reason, idempotencyKey, refund.getId());
            refund.setProviderRefundId(result.providerRefundId());
            refund.setProviderStatus(result.status());

            String status = result.status() == null ? "" : result.status().trim().toUpperCase(Locale.ROOT);
            if ("REFUNDED".equals(status) || "PROCESSED".equals(status) || "SUCCESS".equals(status)) {
                refund.setLedgerApplied(true);
                refund.setDisbursedAt(Instant.now());
                refund.setProcessedAt(Instant.now());
                refund.setStatus(policyRefundable.compareTo(paid) >= 0
                        ? RefundStatus.REFUNDED : RefundStatus.PARTIALLY_REFUNDED);
                if (refund.getStatus() == RefundStatus.REFUNDED) {
                    cancellationRegistry.require(type).markRefunded(bookingId);
                }
                notificationService.notify(quote.userId(), NotificationType.REFUND_COMPLETED,
                        "Refund completed",
                        refund.getCurrency() + " " + policyRefundable + " refunded.",
                        bookingId);
            } else if ("FAILED".equals(status) || "FAILURE".equals(status)) {
                refund.setStatus(RefundStatus.FAILED);
                refund.setFailureReason("Provider reported failure");
                refund.setProcessedAt(Instant.now());
                log.warn("Refund provider failed bookingId={} entityType={} (no secrets logged)",
                        bookingId, type);
            } else {
                refund.setStatus(RefundStatus.PROCESSING);
                log.info("Refund pending provider confirmation bookingId={} entityType={}", bookingId, type);
            }
            refund = refundRepository.save(refund);
        } catch (BookingException ex) {
            log.warn("Refund provider unavailable bookingId={} entityType={}: {}",
                    bookingId, type, ex.getMessage());
            refund.setStatus(RefundStatus.MANUAL_REVIEW);
            refund.setFailureReason(safeMessage(ex));
            refund.setProcessedAt(Instant.now());
            refund = refundRepository.save(refund);
            notificationService.notify(quote.userId(), NotificationType.REFUND_REQUESTED,
                    "Refund under review",
                    "Your booking was cancelled. Refund of " + refund.getCurrency() + " "
                            + policyRefundable + " is under review.",
                    bookingId);
        } catch (RuntimeException ex) {
            log.error("Refund failed bookingId={} entityType={}: {}", bookingId, type, ex.getMessage());
            refund.setStatus(RefundStatus.FAILED);
            refund.setFailureReason("Provider error");
            refund.setProcessedAt(Instant.now());
            refund = refundRepository.save(refund);
        }

        notifyCancelled(quote.userId(), bookingId, refund);
        return toCancellationResult(refund, cancelledNow, !cancelledNow);
    }

    @Transactional
    public void onProviderRefundConfirmed(String providerRefundId, BigDecimal amount) {
        if (providerRefundId == null || providerRefundId.isBlank()) {
            return;
        }
        PlatformRefund refund = refundRepository.findByProviderRefundIdAndDeletedFalse(providerRefundId).orElse(null);
        if (refund == null) {
            return;
        }
        if (refund.getStatus() == RefundStatus.REFUNDED
                || refund.getStatus() == RefundStatus.PARTIALLY_REFUNDED
                || refund.getStatus() == RefundStatus.COMPLETED) {
            return;
        }
        BigDecimal paid = refund.getPaidAmount() != null ? refund.getPaidAmount() : BigDecimal.ZERO;
        BigDecimal applied = amount != null ? amount : refund.getApprovedAmount();
        if (applied == null) {
            applied = refund.getRequestedAmount();
        }
        refund.setLedgerApplied(true);
        refund.setDisbursedAt(Instant.now());
        refund.setProcessedAt(Instant.now());
        refund.setProviderStatus("REFUNDED");
        refund.setStatus(applied.compareTo(paid) >= 0 ? RefundStatus.REFUNDED : RefundStatus.PARTIALLY_REFUNDED);
        refundRepository.save(refund);
        if (refund.getStatus() == RefundStatus.REFUNDED) {
            cancellationRegistry.require(refund.getEntityType()).markRefunded(refund.getBookingId());
        }
    }

    @Transactional
    public void onProviderRefundFailed(String providerRefundId, String reason) {
        if (providerRefundId == null || providerRefundId.isBlank()) {
            return;
        }
        refundRepository.findByProviderRefundIdAndDeletedFalse(providerRefundId).ifPresent(refund -> {
            if (refund.getStatus() == RefundStatus.REFUNDED
                    || refund.getStatus() == RefundStatus.PARTIALLY_REFUNDED
                    || refund.getStatus() == RefundStatus.COMPLETED) {
                return;
            }
            refund.setStatus(RefundStatus.FAILED);
            refund.setFailureReason(reason != null ? reason : "Provider refund failed");
            refund.setProcessedAt(Instant.now());
            refundRepository.save(refund);
        });
    }

    @Transactional(readOnly = true)
    public RefundResponse getRefundForBooking(PlatformEntityType type, UUID bookingId, UUID userId) {
        PlatformRefund refund = refundRepository
                .findFirstByEntityTypeAndBookingIdAndDeletedFalseOrderByCreatedAtDesc(type, bookingId)
                .orElseThrow(() -> new BookingException("Refund not found", HttpStatus.NOT_FOUND));
        if (!SecurityUtils.hasRole("ADMIN") && !refund.getUserId().equals(userId)) {
            throw new BookingException("Not authorized", HttpStatus.FORBIDDEN);
        }
        return toRefundResponse(refund);
    }

    private void notifyCancelled(UUID userId, UUID bookingId, PlatformRefund refund) {
        notificationService.notify(userId, NotificationType.BOOKING_CANCELLED,
                "Booking cancelled",
                refundMessage(refund),
                bookingId);
    }

    private static String refundMessage(PlatformRefund refund) {
        if (refund.getStatus() == RefundStatus.NOT_REQUIRED) {
            return "Your booking was cancelled. No refund was due.";
        }
        if (refund.getStatus() == RefundStatus.REFUNDED || refund.getStatus() == RefundStatus.COMPLETED) {
            return "Your booking was cancelled. Refund of " + refund.getCurrency() + " "
                    + refund.getApprovedAmount() + " completed.";
        }
        if (refund.getStatus() == RefundStatus.PARTIALLY_REFUNDED) {
            return "Your booking was cancelled. Partial refund of " + refund.getCurrency() + " "
                    + refund.getApprovedAmount() + " completed.";
        }
        if (refund.getStatus() == RefundStatus.PROCESSING || refund.getStatus() == RefundStatus.PENDING) {
            return "Your booking was cancelled. Refund of " + refund.getCurrency() + " "
                    + refund.getApprovedAmount() + " is processing.";
        }
        return "Your booking was cancelled. Refund status: " + refund.getStatus() + ".";
    }

    private boolean isTerminalOrInFlight(RefundStatus status) {
        return status != null && IN_FLIGHT.contains(status);
    }

    private static boolean isCompensationActor(BookingCancellationHandler.CancellationActor actor) {
        return actor == BookingCancellationHandler.CancellationActor.PARTNER
                || actor == BookingCancellationHandler.CancellationActor.ADMIN
                || actor == BookingCancellationHandler.CancellationActor.SYSTEM;
    }

    private static boolean isCompensationPolicy(RefundPolicyType type) {
        return type == RefundPolicyType.PARTNER_COMPENSATION
                || type == RefundPolicyType.TRIP_CANCELLATION;
    }

    private RefundType classify(BigDecimal refundable, BigDecimal paid) {
        return paid != null && refundable != null && refundable.compareTo(paid) >= 0
                ? RefundType.FULL : RefundType.PARTIAL;
    }

    private String snapshot(RefundSourceResolver.RefundQuote quote, BigDecimal refundable, BigDecimal paid,
                            RefundPolicyType policyType,
                            BookingCancellationHandler.CancellationActor actor) {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("paidAmount", paid);
            map.put("refundableAmount", refundable);
            map.put("guestPolicyNote", quote.policyNote() != null ? quote.policyNote() : "");
            map.put("guestQuotedAmount", quote.refundableAmount());
            map.put("policyType", policyType.name());
            map.put("cancellationActor", actor.name());
            map.put("partnerFullCompensation", appProperties.getRefund().isPartnerFullCompensation());
            map.put("quotedAt", Instant.now().toString());
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            return quote.policyNote();
        }
    }

    private static String safeMessage(BookingException ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return "Refund provider error";
        }
        return message.length() > 500 ? message.substring(0, 500) : message;
    }

    private CancellationResult toCancellationResult(PlatformRefund refund, boolean cancelledNow, boolean already) {
        return CancellationResult.builder()
                .bookingId(refund.getBookingId())
                .entityType(refund.getEntityType())
                .bookingCancelled(true)
                .alreadyCancelled(already && !cancelledNow)
                .refundId(refund.getId())
                .refundStatus(refund.getStatus())
                .refundType(refund.getType())
                .paidAmount(refund.getPaidAmount())
                .refundAmount(refund.getApprovedAmount() != null
                        ? refund.getApprovedAmount() : refund.getRequestedAmount())
                .currency(refund.getCurrency())
                .policyNote(refund.getPolicyNote())
                .policyType(refund.getPolicyType())
                .cancellationActor(refund.getCancellationActor())
                .message(refundMessage(refund))
                .build();
    }

    RefundResponse toRefundResponse(PlatformRefund r) {
        return RefundResponse.builder()
                .id(r.getId())
                .entityType(r.getEntityType())
                .bookingId(r.getBookingId())
                .userId(r.getUserId())
                .partnerId(r.getPartnerId())
                .currency(r.getCurrency())
                .paidAmount(r.getPaidAmount())
                .requestedAmount(r.getRequestedAmount())
                .approvedAmount(r.getApprovedAmount())
                .type(r.getType())
                .status(r.getStatus())
                .reason(r.getReason())
                .policyNote(r.getPolicyNote())
                .adminNote(r.getAdminNote())
                .processedAt(r.getProcessedAt())
                .createdAt(r.getCreatedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }
}
