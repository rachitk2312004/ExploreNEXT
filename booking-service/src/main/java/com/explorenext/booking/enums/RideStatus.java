package com.explorenext.booking.enums;

/** Lifecycle of a taxi ride booking. */
public enum RideStatus {
    /** Guest requested a ride; awaiting operator acceptance. Holds nothing yet. */
    REQUESTED,
    /** Operator accepted the request. */
    ACCEPTED,
    /** A specific vehicle + driver have been assigned. */
    DRIVER_ASSIGNED,
    /** Driver is en route to the pickup point. */
    DRIVER_ARRIVING,
    /** Trip is underway. */
    RIDE_STARTED,
    /** Trip finished. */
    RIDE_COMPLETED,
    /** Cancelled by guest, operator, or admin. */
    CANCELLED,
    /** Cancelled and refunded. */
    REFUNDED;

    /** Statuses that occupy a vehicle/driver and therefore conflict with new assignments. */
    public boolean occupiesResources() {
        return this == ACCEPTED || this == DRIVER_ASSIGNED || this == DRIVER_ARRIVING || this == RIDE_STARTED;
    }

    public boolean isTerminated() {
        return this == RIDE_COMPLETED || this == CANCELLED || this == REFUNDED;
    }

    public boolean isCancellable() {
        return this == REQUESTED || this == ACCEPTED || this == DRIVER_ASSIGNED || this == DRIVER_ARRIVING;
    }
}
