package com.explorenext.booking.transport.rental;

import java.time.Duration;
import java.time.Instant;

/**
 * Validated pickup/return window for a self-drive rental. Shared by bike and car.
 */
public record RentalPeriod(Instant pickupAt, Instant returnAt) {
    public RentalPeriod {
        if (pickupAt == null || returnAt == null) {
            throw new IllegalArgumentException("Pickup and return times are required");
        }
        if (!returnAt.isAfter(pickupAt)) {
            throw new IllegalArgumentException("Return must be after pickup");
        }
    }

    public Duration duration() {
        return Duration.between(pickupAt, returnAt);
    }

    public long hours() {
        return Math.max(1, duration().toHours());
    }

    public long days() {
        long h = duration().toHours();
        return Math.max(1, (h + 23) / 24);
    }

    public long weeks() {
        return Math.max(1, (days() + 6) / 7);
    }

    public boolean overlaps(RentalPeriod other) {
        return pickupAt.isBefore(other.returnAt) && returnAt.isAfter(other.pickupAt);
    }

    public boolean overlaps(Instant start, Instant end) {
        return pickupAt.isBefore(end) && returnAt.isAfter(start);
    }
}
