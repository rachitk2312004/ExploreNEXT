package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.entity.House;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.ListingOwnerResolver;
import com.explorenext.booking.repository.HouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/** Resolves the owning partner-user and display name for HOUSE listings. */
@Component
@RequiredArgsConstructor
public class HouseOwnerResolver implements ListingOwnerResolver {
    private final HouseRepository houseRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.HOUSE;
    }

    @Override
    public Optional<UUID> ownerUserId(UUID entityId) {
        return houseRepository.findByIdAndDeletedFalse(entityId)
                .map(h -> h.getPartner().getUserId());
    }

    @Override
    public String displayName(UUID entityId) {
        return houseRepository.findByIdAndDeletedFalse(entityId)
                .map(House::getName)
                .orElse("Homestay");
    }
}
