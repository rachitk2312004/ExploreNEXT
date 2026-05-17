package com.explorenext.auth.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.util.Arrays;

/**
 * Binds comma-separated GOOGLE_MOBILE_CLIENT_IDS env var into app.google.client-ids list.
 */
@Configuration
@RequiredArgsConstructor
public class OAuthClientIdsPropertyBinder {

    private final AppProperties appProperties;

    @PostConstruct
    void bindMobileClientIds() {
        if (appProperties.getGoogle().getClientIds() == null
                || appProperties.getGoogle().getClientIds().isEmpty()) {
            String raw = System.getenv("GOOGLE_MOBILE_CLIENT_IDS");
            if (StringUtils.hasText(raw)) {
                appProperties.getGoogle().setClientIds(
                        Arrays.stream(raw.split(","))
                                .map(String::trim)
                                .filter(StringUtils::hasText)
                                .toList()
                );
            }
        }
    }
}
