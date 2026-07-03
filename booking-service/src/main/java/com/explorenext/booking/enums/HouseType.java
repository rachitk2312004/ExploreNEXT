package com.explorenext.booking.enums;

/**
 * Local-house / homestay property types. New types can be added here without any
 * schema change (the column is stored as STRING). Legacy values ENTIRE_HOME and
 * PRIVATE_ROOM are retained for backward compatibility with V5 rows.
 */
public enum HouseType {
    ENTIRE_HOUSE,
    APARTMENT,
    VILLA,
    COTTAGE,
    FARM_STAY,
    CABIN,
    STUDIO,
    BUNGALOW,
    // ── legacy (V5) ──
    ENTIRE_HOME,
    PRIVATE_ROOM
}
