package com.explorenext.booking.platform.service;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.refund.FinanceRefundBridge;
import com.explorenext.booking.finance.spi.RefundResult;
import com.explorenext.booking.platform.dto.RefundResponse;
import com.explorenext.booking.platform.entity.PlatformRefund;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.enums.RefundType;
import com.explorenext.booking.platform.repository.PlatformRefundRepository;
import com.explorenext.booking.platform.spi.RefundSourceRegistry;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Legacy guest REQUESTED → admin approve/complete workflow.
 * <p>
 * Money movement for cancellations is owned by {@link CancellationRefundService}.
 * This path must not create a second disbursement when any non-{@link RefundStatus#REJECTED}
 * refund already exists for the booking (including FAILED / MANUAL_REVIEW / PROCESSING).
 */
@Service
@RequiredArgsConstructor
public class RefundService {
    /** Block second refund rows for any state except a prior REJECTED request. */
    private static final List<RefundStatus> BLOCKING = Arrays.stream(RefundStatus.values())
            .filter(s -> s != RefundStatus.REJECTED)
            .toList();

    private final PlatformRefundRepository repository;
    private final RefundSourceRegistry sourceRegistry;
    private final NotificationService notificationService;
    private final FinanceRefundBridge financeRefundBridge;
    private final RefundAuthorization refundAuthorization;

    /** Preview the policy-computed refundable amount without creating a request. */
    public RefundSourceResolver.RefundQuote preview(PlatformEntityType type, UUID bookingId, UUID actorUserId) {
        RefundSourceResolver.RefundQuote quote = sourceRegistry.quote(type, bookingId);
        refundAuthorization.assertCanAccessQuote(quote, actorUserId);
        return quote;
    }

    @Transactional
    public RefundResponse request(PlatformEntityType type, UUID bookingId, UUID requesterUserId, String reason) {
        RefundSourceResolver.RefundQuote quote = sourceRegistry.quote(type, bookingId);
        refundAuthorization.assertCanAccessQuote(quote, requesterUserId);
        if (!SecurityUtils.hasRole("ADMIN") && !quote.userId().equals(requesterUserId)) {
            throw new BookingException("You can only request refunds for your own bookings", HttpStatus.FORBIDDEN);
        }
        assertNoBlockingRefund(type, bookingId, null);
        PlatformRefund refund = PlatformRefund.builder()
                .entityType(type)
                .bookingId(bookingId)
                .userId(quote.userId())
                .partnerId(quote.partnerId())
                .currency(quote.currency())
                .paidAmount(quote.paidAmount())
                .requestedAmount(quote.refundableAmount())
                .type(classify(quote.refundableAmount(), quote.paidAmount()))
                .status(RefundStatus.REQUESTED)
                .reason(reason)
                .policyNote(quote.policyNote())
                .requestedBy(requesterUserId)
                .build();
        refund = repository.save(refund);
        notificationService.notify(quote.userId(), NotificationType.REFUND_REQUESTED, "Refund requested",
                "We received your refund request. Eligible amount: " + quote.currency() + " " + quote.refundableAmount()
                        + " (" + quote.policyNote() + ")", bookingId);
        return toResponse(refund);
    }

    @Transactional
    public RefundResponse approve(UUID refundId, UUID adminId, String note, BigDecimal amountOverride) {
        PlatformRefund refund = requireStatus(refundId, RefundStatus.REQUESTED);
        BigDecimal amount = amountOverride != null ? amountOverride : refund.getRequestedAmount();
        if (amount.compareTo(refund.getPaidAmount()) > 0) {
            throw new BookingException("Approved amount cannot exceed the amount paid", HttpStatus.BAD_REQUEST);
        }
        refund.setApprovedAmount(amount);
        refund.setType(classify(amount, refund.getPaidAmount()));
        refund.setStatus(RefundStatus.APPROVED);
        refund.setAdminNote(note);
        refund.setProcessedBy(adminId);
        refund.setProcessedAt(Instant.now());
        PlatformRefund saved = repository.save(refund);
        notificationService.notify(refund.getUserId(), NotificationType.REFUND_APPROVED, "Refund approved",
                refund.getCurrency() + " " + amount + " refund approved and will be processed shortly.",
                refund.getBookingId());
        return toResponse(saved);
    }

    @Transactional
    public RefundResponse reject(UUID refundId, UUID adminId, String note) {
        PlatformRefund refund = requireStatus(refundId, RefundStatus.REQUESTED);
        refund.setStatus(RefundStatus.REJECTED);
        refund.setAdminNote(note);
        refund.setProcessedBy(adminId);
        refund.setProcessedAt(Instant.now());
        PlatformRefund saved = repository.save(refund);
        notificationService.notify(refund.getUserId(), NotificationType.REFUND_REJECTED, "Refund rejected",
                "Your refund request was rejected" + (note == null || note.isBlank() ? "." : ": " + note),
                refund.getBookingId());
        return toResponse(saved);
    }

    /**
     * Admin disbursement for legacy REQUESTED→APPROVED rows only.
     * Blocked when another non-REJECTED refund already exists for the booking
     * (e.g. cancellation path FAILED / MANUAL_REVIEW / PROCESSING).
     */
    @Transactional
    public RefundResponse complete(UUID refundId, UUID adminId) {
        PlatformRefund refund = requireStatus(refundId, RefundStatus.APPROVED);
        assertNoBlockingRefund(refund.getEntityType(), refund.getBookingId(), refund.getId());

        refund.setStatus(RefundStatus.PROCESSING);
        refund.setProcessedBy(adminId);
        refund = repository.save(refund);

        try {
            RefundResult result = financeRefundBridge.disburse(refund);
            String status = result.status() == null ? "" : result.status().trim().toUpperCase(Locale.ROOT);
            BigDecimal paid = refund.getPaidAmount() != null ? refund.getPaidAmount() : BigDecimal.ZERO;
            BigDecimal approved = refund.getApprovedAmount() != null
                    ? refund.getApprovedAmount() : refund.getRequestedAmount();
            if ("REFUNDED".equals(status) || "PROCESSED".equals(status) || "SUCCESS".equals(status)) {
                refund.setLedgerApplied(true);
                refund.setDisbursedAt(Instant.now());
                refund.setProcessedAt(Instant.now());
                refund.setStatus(approved != null && approved.compareTo(paid) >= 0
                        ? RefundStatus.REFUNDED : RefundStatus.PARTIALLY_REFUNDED);
                notificationService.notify(refund.getUserId(), NotificationType.REFUND_COMPLETED, "Refund completed",
                        refund.getCurrency() + " " + approved + " has been refunded.",
                        refund.getBookingId());
            } else if ("FAILED".equals(status) || "FAILURE".equals(status)) {
                refund.setStatus(RefundStatus.FAILED);
                refund.setFailureReason("Provider reported failure");
                refund.setProcessedAt(Instant.now());
            } else {
                refund.setStatus(RefundStatus.PROCESSING);
            }
        } catch (BookingException ex) {
            refund.setStatus(RefundStatus.MANUAL_REVIEW);
            refund.setFailureReason(ex.getMessage() != null && ex.getMessage().length() > 500
                    ? ex.getMessage().substring(0, 500) : ex.getMessage());
            refund.setProcessedAt(Instant.now());
        } catch (RuntimeException ex) {
            refund.setStatus(RefundStatus.FAILED);
            refund.setFailureReason("Provider error");
            refund.setProcessedAt(Instant.now());
        }

        PlatformRefund saved = repository.save(refund);
        return toResponse(saved);
    }

    public PageResponse<RefundResponse> myRefunds(UUID userId, int page, int size) {
        return PageResponse.from(repository
                .findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    public PageResponse<RefundResponse> adminList(RefundStatus status, int page, int size) {
        RefundStatus s = status == null ? RefundStatus.REQUESTED : status;
        return PageResponse.from(repository
                .findByStatusAndDeletedFalseOrderByCreatedAtDesc(s, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    private void assertNoBlockingRefund(PlatformEntityType type, UUID bookingId, UUID excludeId) {
        boolean blocked = excludeId == null
                ? repository.existsByEntityTypeAndBookingIdAndStatusInAndDeletedFalse(type, bookingId, BLOCKING)
                : repository.existsByEntityTypeAndBookingIdAndStatusInAndIdNotAndDeletedFalse(
                        type, bookingId, BLOCKING, excludeId);
        if (blocked) {
            throw new BookingException(
                    "A refund is already in progress or unresolved for this booking",
                    HttpStatus.CONFLICT);
        }
    }

    private RefundType classify(BigDecimal refundable, BigDecimal paid) {
        return paid != null && refundable != null && refundable.compareTo(paid) >= 0
                ? RefundType.FULL : RefundType.PARTIAL;
    }

    private PlatformRefund requireStatus(UUID refundId, RefundStatus expected) {
        PlatformRefund refund = repository.findByIdAndDeletedFalse(refundId)
                .orElseThrow(() -> new BookingException("Refund not found", HttpStatus.NOT_FOUND));
        if (refund.getStatus() != expected) {
            throw new BookingException("Refund must be " + expected + " for this action", HttpStatus.BAD_REQUEST);
        }
        return refund;
    }

    private RefundResponse toResponse(PlatformRefund r) {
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
