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
