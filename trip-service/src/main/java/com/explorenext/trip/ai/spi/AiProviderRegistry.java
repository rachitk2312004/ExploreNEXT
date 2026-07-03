package com.explorenext.trip.ai.spi;

import com.explorenext.trip.ai.enums.AiProviderType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class AiProviderRegistry {
    private final Map<AiProviderType, AiProvider> providers = new EnumMap<>(AiProviderType.class);

    public AiProviderRegistry(List<AiProvider> providerBeans) {
        for (AiProvider provider : providerBeans) {
            providers.put(provider.providerType(), provider);
        }
    }

    public AiProvider get(AiProviderType type) {
        return providers.getOrDefault(type, getDefault());
    }

    public AiProvider getDefault() {
        return providers.get(AiProviderType.MOCK);
    }
}
