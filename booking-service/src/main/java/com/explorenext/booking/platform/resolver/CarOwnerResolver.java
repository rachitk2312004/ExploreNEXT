package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.entity.CarRentalOperator;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.ListingOwnerResolver;
import com.explorenext.booking.repository.CarRentalOperatorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CarOwnerResolver implements ListingOwnerResolver {
    private final CarRentalOperatorRepository operatorRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.CAR;
    }

    @Override
    public Optional<UUID> ownerUserId(UUID entityId) {
        return operatorRepository.findByIdAndDeletedFalse(entityId)
                .map(o -> o.getPartner().getUserId());
    }

    @Override
    public String displayName(UUID entityId) {
        return operatorRepository.findByIdAndDeletedFalse(entityId)
                .map(CarRentalOperator::getName)
                .orElse("Car rental operator");
    }
}
