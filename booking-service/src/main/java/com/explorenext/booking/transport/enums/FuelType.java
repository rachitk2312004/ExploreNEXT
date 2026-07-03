package com.explorenext.booking.transport.enums;

/**
 * Fuel type shared by every transport vertical (taxi, bus, bike rental, car rental).
 * Add new values here without touching vertical-specific code.
 */
public enum FuelType {
    PETROL,
    DIESEL,
    CNG,
    ELECTRIC,
    HYBRID
}
