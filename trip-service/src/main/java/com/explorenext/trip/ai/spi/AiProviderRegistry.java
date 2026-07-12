package com.explorenext.trip.ai.spi;

import com.explorenext.trip.ai.enums.AiProviderType;
import com.explorenext.trip.exception.TripException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class AiProviderRegistry {
    private final Map<AiProviderType, AiProvider> providers = new EnumMap<>(AiProviderType.class);
    private final AiProviderSelector selector;

    public AiProviderRegistry(List<AiProvider> providerBeans, AiProviderSelector selector) {
        this.selector = selector;
        for (AiProvider provider : providerBeans) {
            providers.put(provider.providerType(), provider);
        }
    }

    public AiProvider get(AiProviderType type) {
        AiProvider provider = providers.get(type);
        if (provider == null) {
            throw new TripException(
                    "AI provider " + type + " is not available",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI_UNAVAILABLE");
        }
        return provider;
    }

    public AiProvider getDefault() {
        return get(selector.resolve());
    }
}
