package com.explorenext.booking.finance.spi;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Collects every {@link PaymentProvider} bean and dispatches by provider type. */
@Component
public class PaymentProviderRegistry {
    private final Map<PaymentProviderType, PaymentProvider> providers;
    private final PaymentProvider defaultProvider;

    public PaymentProviderRegistry(List<PaymentProvider> beans) {
        Map<PaymentProviderType, PaymentProvider> map = new EnumMap<>(PaymentProviderType.class);
        for (PaymentProvider provider : beans) {
            map.put(provider.providerType(), provider);
        }
        if (map.isEmpty()) {
            throw new IllegalStateException("At least one PaymentProvider bean must be registered");
        }
        this.providers = Map.copyOf(map);
        // Prefer MOCK when present (local/test); otherwise Razorpay (production).
        PaymentProvider preferred = map.get(PaymentProviderType.MOCK);
        if (preferred == null) {
            preferred = map.get(PaymentProviderType.RAZORPAY);
        }
        if (preferred == null) {
            preferred = map.values().iterator().next();
        }
        this.defaultProvider = preferred;
    }

    public PaymentProvider getByType(PaymentProviderType type) {
        PaymentProvider provider = providers.get(type);
        if (provider == null) {
            throw new BookingException("Payment provider not supported: " + type, HttpStatus.BAD_REQUEST);
        }
        return provider;
    }

    public PaymentProvider getDefault() {
        return defaultProvider;
    }
}
