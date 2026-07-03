package com.explorenext.booking.platform.service;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.refund.FinanceRefundBridge;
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
import java.util.List;
import java.util.UUID;

/**
 * Reusable refund lifecycle. Guests request a refund for a booking; the amount is
 * computed from the vertical's cancellation policy. Admins approve / reject /
 * complete it. Works for any booking vertical that registers a RefundSourceResolver.
 */
@Service
@RequiredArgsConstructor
public class RefundService {
    private static final List<RefundStatus> ACTIVE = List.of(
            RefundStatus.REQUESTED, RefundStatus.APPROVED, RefundStatus.COMPLETED);

    private final PlatformRefundRepository repository;
    private final RefundSourceRegistry sourceRegistry;
    private final NotificationService notificationService;
    private final FinanceRefundBridge financeRefundBridge;

    /** Preview the policy-computed refundable amount without creating a request. */
    public RefundSourceResolver.RefundQuote preview(PlatformEntityType type, UUID bookingId) {
        return sourceRegistry.quote(type, bookingId);
    }

    @Transactional
    public RefundResponse request(PlatformEntityType type, UUID bookingId, UUID requesterUserId, String reason) {
        RefundSourceResolver.RefundQuote quote = sourceRegistry.quote(type, bookingId);
        if (!SecurityUtils.hasRole("ADMIN") && !quote.userId().equals(requesterUserId)) {
            throw new BookingException("You can only request refunds for your own bookings", HttpStatus.FORBIDDEN);
        }
        if (repository.existsByEntityTypeAndBookingIdAndStatusInAndDeletedFalse(type, bookingId, ACTIVE)) {
            throw new BookingException("A refund is already in progress for this booking", HttpStatus.CONFLICT);
        }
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

    @Transactional
    public RefundResponse complete(UUID refundId, UUID adminId) {
        PlatformRefund refund = requireStatus(refundId, RefundStatus.APPROVED);
        refund.setStatus(RefundStatus.COMPLETED);
        refund.setProcessedBy(adminId);
        refund.setProcessedAt(Instant.now());
        PlatformRefund saved = repository.save(refund);
        financeRefundBridge.disburse(saved);
        notificationService.notify(refund.getUserId(), NotificationType.REFUND_COMPLETED, "Refund completed",
                refund.getCurrency() + " " + refund.getApprovedAmount() + " has been refunded.",
                refund.getBookingId());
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
