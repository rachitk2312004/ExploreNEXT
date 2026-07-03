package com.explorenext.trip.ai.spi;

import com.explorenext.trip.ai.enums.AiProviderType;

public interface AiProvider {
    AiProviderType providerType();

    String complete(AiCompletionRequest request);
}
