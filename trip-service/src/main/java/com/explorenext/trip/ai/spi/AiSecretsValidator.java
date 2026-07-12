package com.explorenext.trip.ai.spi;

import com.explorenext.trip.ai.enums.AiProviderType;
import com.explorenext.trip.config.AppProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Fails startup when production AI configuration is unsafe or incomplete.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiSecretsValidator {
    private final AppProperties appProperties;
    private final Environment environment;

    @PostConstruct
    public void validate() {
        boolean prod = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        String configured = appProperties.getAi().getProvider();
        AiProviderType provider;
        try {
            provider = AiProviderType.valueOf(configured.trim().toUpperCase());
        } catch (Exception ex) {
            throw new IllegalStateException("Invalid AI_PROVIDER: " + configured);
        }

        if (prod && AiProviderSelector.isNonProdOnly(provider)) {
            throw new IllegalStateException(
                    "AI_PROVIDER=" + provider
                            + " is not allowed in production. Use OPENAI with a real API key.");
        }
        if (prod && (provider == AiProviderType.GEMINI || provider == AiProviderType.CLAUDE)) {
            throw new IllegalStateException(
                    "AI_PROVIDER=" + provider + " is not implemented for production. Use OPENAI.");
        }
        if (provider == AiProviderType.OPENAI) {
            if (!appProperties.getAi().getOpenai().isConfigured()) {
                if (prod) {
                    throw new IllegalStateException(
                            "AI_PROVIDER=OPENAI requires OPENAI_API_KEY");
                }
                log.warn("AI_PROVIDER=OPENAI but OPENAI_API_KEY is missing — MOCK may be used in non-prod");
                return;
            }
            log.info("AI provider: OPENAI (model={})", appProperties.getAi().getOpenai().getModel());
        } else {
            log.info("AI provider: {} (non-production)", provider);
        }
    }
}
