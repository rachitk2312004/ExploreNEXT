package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.entity.Hostel;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.ListingOwnerResolver;
import com.explorenext.booking.repository.HostelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/** Resolves the owning partner-user and display name for HOSTEL listings. */
@Component
@RequiredArgsConstructor
public class HostelOwnerResolver implements ListingOwnerResolver {
    private final HostelRepository hostelRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.HOSTEL;
    }

    @Override
    public Optional<UUID> ownerUserId(UUID entityId) {
        return hostelRepository.findByIdAndDeletedFalse(entityId)
                .map(h -> h.getPartner().getUserId());
    }

    @Override
    public String displayName(UUID entityId) {
        return hostelRepository.findByIdAndDeletedFalse(entityId)
                .map(Hostel::getName)
                .orElse("Hostel");
    }
}
