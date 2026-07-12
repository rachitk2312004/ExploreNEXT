package com.explorenext.notification.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private JwtProperties jwt = new JwtProperties();
    private String internalServiceKey = "explorenext-internal-dev";
    private PushProperties push = new PushProperties();

    @Getter
    @Setter
    public static class JwtProperties {
        private String secret;
    }

    @Getter
    @Setter
    public static class PushProperties {
        private boolean enabled = true;
        private String expoAccessToken = "";
        private int maxAttempts = 3;
    }

    public boolean isPushEnabled() {
        return push == null || push.isEnabled();
    }
}
