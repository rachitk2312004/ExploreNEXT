package com.explorenext.booking.enums;

import java.util.EnumSet;
import java.util.Set;

public enum BikeBookingStatus {
    REQUESTED, CONFIRMED, PICKED_UP, RETURNED, CANCELLED, REFUNDED;

    private static final Set<BikeBookingStatus> OCCUPIES_BIKE = EnumSet.of(REQUESTED, CONFIRMED, PICKED_UP);

    public boolean occupiesBike() {
        return OCCUPIES_BIKE.contains(this);
    }
}
