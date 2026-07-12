package com.explorenext.social.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private JwtProperties jwt = new JwtProperties();
    private CloudinaryProperties cloudinary = new CloudinaryProperties();
    private BookingServiceProperties bookingService = new BookingServiceProperties();
    private FeedProperties feed = new FeedProperties();
    private UploadProperties upload = new UploadProperties();
    private String internalServiceKey = "explorenext-internal-dev";
    /** Base URL of notification-service (async push / inbox ingest). */
    private String notificationServiceBaseUrl = "http://localhost:8085";
    private NotificationOutboxProperties notificationOutbox = new NotificationOutboxProperties();
    private AuthServiceProperties authService = new AuthServiceProperties();

    @Getter
    @Setter
    public static class NotificationOutboxProperties {
        private long pollMs = 5000;
        private int maxAttempts = 8;
        private int batchSize = 50;
        /**
         * How long a PROCESSING claim stays exclusive without renewal.
         * Active workers renew claimed_at during ingest; crashed workers stop renewing
         * and another worker may reclaim after this window.
         */
        private long leaseSeconds = 60;
        /** Optional stable worker id for claim_owner; defaults to hostname + short UUID. */
        private String workerId;
    }

    @Getter
    @Setter
    public static class AuthServiceProperties {
        private String baseUrl = "http://localhost:8080";
        private boolean entitlementCheckEnabled = true;
        private long entitlementCacheTtlSeconds = 60;
    }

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
    public static class BookingServiceProperties {
        private String baseUrl = "http://localhost:8083";
        private boolean eligibilityStub = false;
        private String internalServiceKey = "explorenext-internal-dev";
    }

    @Getter
    @Setter
    public static class FeedProperties {
        private long trendingCacheTtlSeconds = 300;
        private int pageSizeDefault = 20;
    }

    @Getter
    @Setter
    public static class UploadProperties {
        private long maxFileSizeBytes = 10_485_760;
        private int maxMediaPerPost = 10;
    }
}
