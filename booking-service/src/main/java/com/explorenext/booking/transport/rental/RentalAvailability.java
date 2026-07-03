package com.explorenext.booking.transport.rental;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Generic availability checker for date-range fleet rentals.
 * Verticals supply active booking windows; this detects overlaps.
 */
@Component
public class RentalAvailability {

    public record BookingWindow(UUID bookingId, Instant pickupAt, Instant returnAt) {}

    public boolean hasConflict(RentalPeriod requested, List<BookingWindow> existing, UUID excludeBookingId) {
        for (BookingWindow w : existing) {
            if (excludeBookingId != null && excludeBookingId.equals(w.bookingId())) continue;
            if (requested.overlaps(w.pickupAt(), w.returnAt())) return true;
        }
        return false;
    }

    public boolean isUnderMaintenance(Instant pickup, Instant returnAt, Instant maintenanceUntil) {
        if (maintenanceUntil == null) return false;
        return pickup.isBefore(maintenanceUntil);
    }
}
