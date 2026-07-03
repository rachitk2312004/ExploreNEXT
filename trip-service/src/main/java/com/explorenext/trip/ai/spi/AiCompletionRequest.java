package com.explorenext.trip.ai.spi;

import com.explorenext.trip.ai.enums.AiProviderType;

public record AiCompletionRequest(String systemPrompt, String userPrompt, int maxTokens) {}
