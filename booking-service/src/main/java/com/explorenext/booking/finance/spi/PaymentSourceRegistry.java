package com.explorenext.booking.finance.spi;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Collects every {@link PaymentSourceResolver} bean and dispatches by entity type. */
@Component
public class PaymentSourceRegistry {
    private final Map<PlatformEntityType, PaymentSourceResolver> resolvers;

    public PaymentSourceRegistry(List<PaymentSourceResolver> beans) {
        Map<PlatformEntityType, PaymentSourceResolver> map = new EnumMap<>(PlatformEntityType.class);
        for (PaymentSourceResolver resolver : beans) {
            map.put(resolver.entityType(), resolver);
        }
        this.resolvers = Map.copyOf(map);
    }

    public PaymentSourceResolver.OrderQuote quote(PlatformEntityType type, UUID bookingId) {
        PaymentSourceResolver resolver = resolvers.get(type);
        if (resolver == null) {
            throw new BookingException("Payments are not supported for " + type, HttpStatus.BAD_REQUEST);
        }
        return resolver.quote(bookingId);
    }

    public boolean supports(PlatformEntityType type) {
        return resolvers.containsKey(type);
    }
}
