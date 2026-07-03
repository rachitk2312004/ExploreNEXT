package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.entity.Hotel;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.ListingOwnerResolver;
import com.explorenext.booking.repository.HotelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/** Resolves the owning partner-user and display name for HOTEL listings. */
@Component
@RequiredArgsConstructor
public class HotelOwnerResolver implements ListingOwnerResolver {
    private final HotelRepository hotelRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.HOTEL;
    }

    @Override
    public Optional<UUID> ownerUserId(UUID entityId) {
        return hotelRepository.findByIdAndDeletedFalse(entityId)
                .map(h -> h.getPartner().getUserId());
    }

    @Override
    public String displayName(UUID entityId) {
        return hotelRepository.findByIdAndDeletedFalse(entityId)
                .map(Hotel::getName)
                .orElse("Hotel");
    }
}
