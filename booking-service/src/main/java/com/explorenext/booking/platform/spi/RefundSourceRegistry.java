package com.explorenext.booking.platform.spi;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Collects every {@link RefundSourceResolver} bean and dispatches by entity type. */
@Component
public class RefundSourceRegistry {
    private final Map<PlatformEntityType, RefundSourceResolver> resolvers = new EnumMap<>(PlatformEntityType.class);

    public RefundSourceRegistry(List<RefundSourceResolver> beans) {
        for (RefundSourceResolver r : beans) {
            resolvers.put(r.entityType(), r);
        }
    }

    public RefundSourceResolver.RefundQuote quote(PlatformEntityType type, UUID bookingId) {
        RefundSourceResolver r = resolvers.get(type);
        if (r == null) {
            throw new BookingException("Refunds are not supported for " + type, HttpStatus.BAD_REQUEST);
        }
        return r.quote(bookingId);
    }

    public boolean supports(PlatformEntityType type) {
        return resolvers.containsKey(type);
    }
}
