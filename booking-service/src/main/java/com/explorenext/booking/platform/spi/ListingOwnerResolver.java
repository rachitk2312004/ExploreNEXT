package com.explorenext.booking.platform.spi;

import com.explorenext.booking.platform.enums.PlatformEntityType;

import java.util.Optional;
import java.util.UUID;

/**
 * SPI implemented once per vertical (hotel, hostel, taxi, …) so the reusable
 * platform modules (moderation, featured, documents, refunds) can resolve the
 * owning partner-user of any listing without vertical-specific code.
 */
public interface ListingOwnerResolver {
    PlatformEntityType entityType();

    /** The user id of the partner that owns the listing, if it exists. */
    Optional<UUID> ownerUserId(UUID entityId);

    /** A human-friendly listing name used in notifications. */
    String displayName(UUID entityId);
}
