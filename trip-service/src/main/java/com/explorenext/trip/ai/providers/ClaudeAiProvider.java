package com.explorenext.trip.ai.providers;

import com.explorenext.trip.ai.enums.AiProviderType;
import com.explorenext.trip.ai.spi.AiCompletionRequest;
import com.explorenext.trip.ai.spi.AiProvider;
import com.explorenext.trip.exception.TripException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Placeholder until a real Claude HTTP client is wired. Non-production only — never fabricates answers.
 */
@Component
@Profile("!prod")
public class ClaudeAiProvider implements AiProvider {
    @Override
    public AiProviderType providerType() {
        return AiProviderType.CLAUDE;
    }

    @Override
    public String complete(AiCompletionRequest request) {
        throw new TripException(
                "Claude AI provider is not configured. Use AI_PROVIDER=OPENAI or MOCK in non-prod.",
                HttpStatus.SERVICE_UNAVAILABLE,
                "AI_UNAVAILABLE");
    }
}
