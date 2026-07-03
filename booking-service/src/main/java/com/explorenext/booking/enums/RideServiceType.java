package com.explorenext.booking.enums;

/**
 * Ride service types offered by a taxi operator. Easily extensible — adding a value
 * here automatically flows through fare estimation, booking, and search.
 */
public enum RideServiceType {
    CITY_RIDE,
    AIRPORT_PICKUP,
    AIRPORT_DROP,
    HOURLY_RENTAL,
    OUTSTATION,
    ONE_WAY,
    ROUND_TRIP;

    /** Whether this service type incurs the flat airport surcharge. */
    public boolean isAirport() {
        return this == AIRPORT_PICKUP || this == AIRPORT_DROP;
    }
}
