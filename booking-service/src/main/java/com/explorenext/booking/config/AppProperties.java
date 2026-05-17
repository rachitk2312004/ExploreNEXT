package com.explorenext.booking.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private JwtProperties jwt = new JwtProperties();
    private CloudinaryProperties cloudinary = new CloudinaryProperties();
    private BookingProperties booking = new BookingProperties();
    private UploadProperties upload = new UploadProperties();
    /** Shared secret for service-to-service calls (e.g. social → booking eligibility). */
    private String internalServiceKey = "explorenext-internal-dev";

    @Getter
    @Setter
    public static class JwtProperties {
        private String secret;
    }

    @Getter
    @Setter
    public static class CloudinaryProperties {
        private String cloudName;
        private String apiKey;
        private String apiSecret;
    }

    @Getter
    @Setter
    public static class BookingProperties {
        private int lockTtlMinutes = 15;
        private String lockKeyPrefix = "booking:lock:";
    }

    @Getter
    @Setter
    public static class UploadProperties {
        private long maxFileSizeBytes = 10_485_760;
        private int maxMediaPerInventory = 20;
        private String allowedImageTypes = "image/jpeg,image/png,image/webp";
        private String allowedDocumentTypes = "image/jpeg,image/png,application/pdf";
    }
}
