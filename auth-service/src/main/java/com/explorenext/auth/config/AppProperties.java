package com.explorenext.auth.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String frontendUrl = "http://localhost:3000";
    private int maxLoginAttempts = 5;
    private int accountLockDurationMinutes = 30;
    private int emailVerificationExpirationHours = 24;
    private int emailVerificationOtpExpirationMinutes = 10;
    private int passwordResetExpirationHours = 1;
    private JwtProperties jwt = new JwtProperties();
    private CloudinaryProperties cloudinary = new CloudinaryProperties();
    private UploadProperties upload = new UploadProperties();
    private GoogleProperties google = new GoogleProperties();
    private OAuthProperties oauth = new OAuthProperties();
    private DevProperties dev = new DevProperties();
    /** Shared secret used by peer services for internal API calls. */
    private String internalServiceKey = "explorenext-internal-dev";

    @Getter
    @Setter
    public static class DevProperties {
        /** When true (dev profile only), new registrations skip email verification. */
        private boolean autoVerifyEmail = false;
    }

    @Getter
    @Setter
    public static class GoogleProperties {
        /** Web OAuth client ID (used for OAuth2 login and ID token verification). */
        private String clientId;
        private String clientSecret;
        /** Additional client IDs (iOS, Android, Expo) accepted for ID token verification. */
        private java.util.List<String> clientIds = new java.util.ArrayList<>();
    }

    @Getter
    @Setter
    public static class OAuthProperties {
        private String successRedirectPath = "/oauth/callback";
        private String failureRedirectPath = "/oauth/error";
    }

    @Getter
    @Setter
    public static class JwtProperties {
        private String secret;
        private long accessExpirationMs = 900_000;
        private long refreshExpirationMs = 604_800_000;
        private long rememberMeRefreshExpirationMs = 2_592_000_000L;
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
    public static class UploadProperties {
        private String allowedContentTypes = "image/jpeg,image/png,application/pdf";
        private long maxSizeBytes = 5_242_880;
    }
}
