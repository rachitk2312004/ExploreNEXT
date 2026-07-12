package com.explorenext.trip.ai.spi;

import com.explorenext.trip.ai.enums.AiProviderType;
import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.exception.TripException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/**
 * Server-side AI provider selection. Client values are never trusted.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiProviderSelector {
    private static final Set<AiProviderType> NON_PROD_ONLY = EnumSet.of(AiProviderType.MOCK);

    private final AppProperties appProperties;
    private final Environment environment;

    public AiProviderType resolve() {
        AiProviderType configured = configuredProvider();
        if (isProd() && NON_PROD_ONLY.contains(configured)) {
            throw new TripException(
                    "AI provider MOCK is not allowed in production",
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "AI_UNAVAILABLE");
        }
        if (configured == AiProviderType.OPENAI && !appProperties.getAi().getOpenai().isConfigured()) {
            if (isProd()) {
                throw new TripException(
                        "OpenAI is not configured",
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "AI_UNAVAILABLE");
            }
            log.warn("AI_PROVIDER=OPENAI but OPENAI_API_KEY is missing — falling back to MOCK for local/test");
            return AiProviderType.MOCK;
        }
        if ((configured == AiProviderType.GEMINI || configured == AiProviderType.CLAUDE) && isProd()) {
            throw new TripException(
                    "AI provider " + configured + " is not supported in production yet. Use OPENAI.",
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "AI_UNAVAILABLE");
        }
        return configured;
    }

    public AiProviderType configuredProvider() {
        String configured = appProperties.getAi().getProvider();
        try {
            return AiProviderType.valueOf(configured.trim().toUpperCase());
        } catch (Exception ex) {
            throw new TripException(
                    "Invalid AI_PROVIDER: " + configured,
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "AI_UNAVAILABLE");
        }
    }

    public boolean isProd() {
        return Arrays.asList(environment.getActiveProfiles()).contains("prod");
    }

    public static boolean isNonProdOnly(AiProviderType type) {
        return type != null && NON_PROD_ONLY.contains(type);
    }
}
