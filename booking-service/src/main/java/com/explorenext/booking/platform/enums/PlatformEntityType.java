package com.explorenext.booking.platform.enums;

/**
 * Listing/business entity types shared by all reusable platform modules
 * (moderation, featured listings, documents, reviews, refunds). Adding a new
 * vertical only requires a new value here plus the relevant SPI resolver.
 */
public enum PlatformEntityType {
    HOTEL,
    HOSTEL,
    HOUSE,
    TAXI,
    BUS,
    BIKE,
    CAR
}
