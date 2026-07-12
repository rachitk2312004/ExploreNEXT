package com.explorenext.trip.service;

import com.explorenext.trip.config.AppProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Production must not invent emergency POIs. When the places provider is enabled,
 * a real Google Maps/Places API key is required.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmergencyPlacesSecretsValidator {
    private final AppProperties appProperties;
    private final Environment environment;

    @PostConstruct
    public void validate() {
        boolean prod = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        String provider = appProperties.getEmergency().getProvider();
        if (provider == null || provider.isBlank()) {
            provider = "GOOGLE_PLACES";
        }
        provider = provider.trim().toUpperCase();

        if ("DISABLED".equals(provider)) {
            log.warn("Emergency places provider DISABLED — emergency search returns unavailable");
            return;
        }
        if (!"GOOGLE_PLACES".equals(provider)) {
            throw new IllegalStateException(
                    "Invalid EMERGENCY_PROVIDER=" + provider + " (use GOOGLE_PLACES or DISABLED)");
        }

        String key = appProperties.getGoogleMapsApiKey();
        boolean configured = key != null && !key.isBlank();
        if (prod && !configured) {
            throw new IllegalStateException(
                    "Production emergency places requires GOOGLE_MAPS_API_KEY "
                            + "(Places Nearby + Details enabled), or set EMERGENCY_PROVIDER=DISABLED");
        }
        if (!configured) {
            log.warn("GOOGLE_MAPS_API_KEY missing — emergency search will return EMERGENCY_PROVIDER_UNAVAILABLE");
        } else {
            log.info("Emergency places provider: GOOGLE_PLACES (API key configured)");
        }
    }
}
