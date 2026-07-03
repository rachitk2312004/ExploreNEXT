package com.explorenext.booking.enums;

import java.util.EnumSet;
import java.util.Set;

public enum BusBookingStatus {
    REQUESTED, CONFIRMED, BOARDED, COMPLETED, CANCELLED, REFUNDED;

    private static final Set<BusBookingStatus> OCCUPIES_SEATS = EnumSet.of(REQUESTED, CONFIRMED, BOARDED, COMPLETED);

    public boolean occupiesSeats() {
        return OCCUPIES_SEATS.contains(this);
    }
}
