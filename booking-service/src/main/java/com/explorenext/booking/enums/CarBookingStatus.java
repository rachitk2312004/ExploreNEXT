package com.explorenext.booking.enums;

import java.util.EnumSet;
import java.util.Set;

public enum CarBookingStatus {
    REQUESTED, CONFIRMED, PICKED_UP, RETURNED, CANCELLED, REFUNDED;

    private static final Set<CarBookingStatus> OCCUPIES_CAR = EnumSet.of(REQUESTED, CONFIRMED, PICKED_UP);

    public boolean occupiesCar() {
        return OCCUPIES_CAR.contains(this);
    }
}
