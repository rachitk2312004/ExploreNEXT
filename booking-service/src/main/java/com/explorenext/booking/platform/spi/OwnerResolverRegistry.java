package com.explorenext.booking.platform.spi;

import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Collects every {@link ListingOwnerResolver} bean and dispatches by entity type. */
@Component
public class OwnerResolverRegistry {
    private final Map<PlatformEntityType, ListingOwnerResolver> resolvers = new EnumMap<>(PlatformEntityType.class);

    public OwnerResolverRegistry(List<ListingOwnerResolver> beans) {
        for (ListingOwnerResolver r : beans) {
            resolvers.put(r.entityType(), r);
        }
    }

    public Optional<UUID> ownerUserId(PlatformEntityType type, UUID entityId) {
        ListingOwnerResolver r = resolvers.get(type);
        return r == null ? Optional.empty() : r.ownerUserId(entityId);
    }

    public String displayName(PlatformEntityType type, UUID entityId) {
        ListingOwnerResolver r = resolvers.get(type);
        return r == null ? type.name() : r.displayName(entityId);
    }
}
