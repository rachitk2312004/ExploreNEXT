package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.entity.BusOperator;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.ListingOwnerResolver;
import com.explorenext.booking.repository.BusOperatorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BusOwnerResolver implements ListingOwnerResolver {
    private final BusOperatorRepository operatorRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.BUS;
    }

    @Override
    public Optional<UUID> ownerUserId(UUID entityId) {
        return operatorRepository.findByIdAndDeletedFalse(entityId)
                .map(o -> o.getPartner().getUserId());
    }

    @Override
    public String displayName(UUID entityId) {
        return operatorRepository.findByIdAndDeletedFalse(entityId)
                .map(BusOperator::getName)
                .orElse("Bus operator");
    }
}
