package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.entity.TaxiOperator;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.ListingOwnerResolver;
import com.explorenext.booking.repository.TaxiOperatorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/** Resolves the owning partner-user and display name for TAXI operator listings. */
@Component
@RequiredArgsConstructor
public class TaxiOwnerResolver implements ListingOwnerResolver {
    private final TaxiOperatorRepository operatorRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.TAXI;
    }

    @Override
    public Optional<UUID> ownerUserId(UUID entityId) {
        return operatorRepository.findByIdAndDeletedFalse(entityId)
                .map(o -> o.getPartner().getUserId());
    }

    @Override
    public String displayName(UUID entityId) {
        return operatorRepository.findByIdAndDeletedFalse(entityId)
                .map(TaxiOperator::getName)
                .orElse("Taxi operator");
    }
}
