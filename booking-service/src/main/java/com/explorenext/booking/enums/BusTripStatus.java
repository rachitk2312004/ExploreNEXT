package com.explorenext.booking.enums;

public enum BusTripStatus {
    SCHEDULED, BOARDING, IN_TRANSIT, COMPLETED, CANCELLED;

    public boolean bookable() {
        return this == SCHEDULED || this == BOARDING;
    }
}
