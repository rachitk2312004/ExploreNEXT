package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.entity.BikeRentalOperator;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.ListingOwnerResolver;
import com.explorenext.booking.repository.BikeRentalOperatorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BikeOwnerResolver implements ListingOwnerResolver {
    private final BikeRentalOperatorRepository operatorRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.BIKE;
    }

    @Override
    public Optional<UUID> ownerUserId(UUID entityId) {
        return operatorRepository.findByIdAndDeletedFalse(entityId)
                .map(o -> o.getPartner().getUserId());
    }

    @Override
    public String displayName(UUID entityId) {
        return operatorRepository.findByIdAndDeletedFalse(entityId)
                .map(BikeRentalOperator::getName)
                .orElse("Bike rental operator");
    }
}
