package com.explorenext.trip.ai.providers;

import com.explorenext.trip.ai.enums.AiProviderType;
import com.explorenext.trip.ai.spi.AiCompletionRequest;
import com.explorenext.trip.ai.spi.AiProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OpenAiProvider implements AiProvider {
    private final MockAiProvider mockAiProvider;

    @Override
    public AiProviderType providerType() {
        return AiProviderType.OPENAI;
    }

    @Override
    public String complete(AiCompletionRequest request) {
        return "[OpenAI stub] " + mockAiProvider.complete(request);
    }
}
