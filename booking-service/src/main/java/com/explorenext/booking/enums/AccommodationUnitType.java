package com.explorenext.booking.enums;

/** Discriminator for the bookable accommodation unit referenced by shared
 *  pricing/availability tables (seasonal_pricing, blocked_dates). */
public enum AccommodationUnitType {
    HOTEL_ROOM, HOSTEL_DORM, HOSTEL_PRIVATE_ROOM, HOUSE
}
