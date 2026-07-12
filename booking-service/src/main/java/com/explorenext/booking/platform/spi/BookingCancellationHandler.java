package com.explorenext.booking.platform.spi;

import com.explorenext.booking.platform.enums.PlatformEntityType;

import java.util.UUID;

/**
 * Thin vertical cancel SPI — inventory/status only. Money movement lives in
 * {@link com.explorenext.booking.platform.service.CancellationRefundService}.
 */
public interface BookingCancellationHandler {
    PlatformEntityType entityType();

    /**
     * Cancel the booking and release inventory exactly once.
     * Must be idempotent when the booking is already cancelled.
     *
     * @return true if this call performed the cancel; false if already cancelled
     */
    boolean cancel(UUID bookingId, UUID actorUserId, CancellationActor actor, String reason);

    /** Mark booking as REFUNDED after a confirmed full (or eligible) provider refund. */
    void markRefunded(UUID bookingId);

    enum CancellationActor {
        GUEST,
        PARTNER,
        ADMIN,
        SYSTEM
    }
}
