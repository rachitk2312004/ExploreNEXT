package com.explorenext.place.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter @Setter
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private JwtProperties jwt = new JwtProperties();
    private CloudinaryProperties cloudinary = new CloudinaryProperties();
    private UploadProperties upload = new UploadProperties();
    private String internalServiceKey = "explorenext-internal-dev";
    private AuthServiceProperties authService = new AuthServiceProperties();

    @Getter @Setter
    public static class AuthServiceProperties {
        private String baseUrl = "http://localhost:8080";
        private boolean entitlementCheckEnabled = true;
        private long entitlementCacheTtlSeconds = 60;
    }

    @Getter @Setter
    public static class JwtProperties { private String secret; }
    @Getter @Setter
    public static class CloudinaryProperties {
        private String cloudName; private String apiKey; private String apiSecret;
    }
    @Getter @Setter
    public static class UploadProperties {
        private int maxMediaPerPlace = 10;
        private long maxFileSizeBytes = 10_485_760;
        private String allowedImageTypes = "image/jpeg,image/png,image/webp";
        private String allowedVideoTypes = "video/mp4,video/quicktime";
    }
}
