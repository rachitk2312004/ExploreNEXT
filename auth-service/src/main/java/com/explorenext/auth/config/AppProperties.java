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
    /** Base URL of notification-service (async push / inbox ingest). */
    private String notificationServiceBaseUrl = "http://localhost:8085";
    private NotificationOutboxProperties notificationOutbox = new NotificationOutboxProperties();
    private RazorpayProperties razorpay = new RazorpayProperties();
    private AdminBootstrapProperties adminBootstrap = new AdminBootstrapProperties();
    private RateLimitProperties rateLimit = new RateLimitProperties();
    private TrustedProxyProperties trustedProxy = new TrustedProxyProperties();

    @Getter
    @Setter
    public static class NotificationOutboxProperties {
        /** Poll interval for outbox relay (ms). */
        private long pollMs = 5000;
        private int maxAttempts = 8;
        private int retentionDays = 7;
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
    public static class RateLimitProperties {
        private boolean enabled = true;
        /**
         * When true (default in production), Redis errors on protected endpoints return 503.
         * Non-production may fail open so local/dev works without Redis.
         */
        private Boolean failClosed;
        private EndpointLimits login = EndpointLimits.of(10, 5, 60);
        private EndpointLimits register = EndpointLimits.of(5, 0, 60);
        private EndpointLimits verifyEmail = EndpointLimits.of(10, 10, 60);
        private EndpointLimits resendVerification = EndpointLimits.of(3, 3, 300);
        private EndpointLimits forgotPassword = EndpointLimits.of(5, 3, 300);
        private EndpointLimits resetPassword = EndpointLimits.of(10, 0, 60);
        private EndpointLimits oauthExchange = EndpointLimits.of(20, 5, 60);
        private EndpointLimits oauthGoogle = EndpointLimits.of(20, 0, 60);
        private EndpointLimits refresh = EndpointLimits.of(60, 0, 60);
    }

    @Getter
    @Setter
    public static class EndpointLimits {
        /** Max requests per IP per window. */
        private int ipLimit = 10;
        /** Max requests per hashed account key per window (0 = disabled). */
        private int accountLimit = 0;
        /** Window length in seconds. */
        private int windowSeconds = 60;

        public static EndpointLimits of(int ipLimit, int accountLimit, int windowSeconds) {
            EndpointLimits limits = new EndpointLimits();
            limits.ipLimit = ipLimit;
            limits.accountLimit = accountLimit;
            limits.windowSeconds = windowSeconds;
            return limits;
        }
    }

    @Getter
    @Setter
    public static class TrustedProxyProperties {
        /**
         * When true, honor X-Forwarded-For / X-Real-IP only if the immediate peer
         * ({@code request.getRemoteAddr()}) is listed in {@link #trustedProxies}.
         */
        private boolean enabled = false;
        /** Comma-separated IPs or CIDRs of load balancers / ingress (e.g. 10.0.0.0/8,127.0.0.1). */
        private String trustedProxies = "127.0.0.1,::1";
    }

    @Getter
    @Setter
    public static class AdminBootstrapProperties {
        /** When true, creates the first admin from email/password env vars if missing. */
        private boolean enabled = false;
        private String email = "";
        private String password = "";
        private String fullName = "Platform Admin";
    }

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

    @Getter
    @Setter
    public static class RazorpayProperties {
        private String keyId;
        private String keySecret;
        private String webhookSecret;
        /** Pre-created Razorpay plan id for ExploreNEXT Premium ₹499/month. */
        private String planId;
        private String planName = "ExploreNEXT Premium";
        /** Price in minor units (paise). 49900 = ₹499. */
        private long planAmountPaise = 49_900L;
        private String currency = "INR";
        /** Cron for Razorpay subscription reconciliation (default every 6 hours). */
        private String reconciliationCron = "0 20 */6 * * *";
        private boolean reconciliationEnabled = true;

        public boolean isConfigured() {
            return keyId != null && !keyId.isBlank()
                    && keySecret != null && !keySecret.isBlank()
                    && planId != null && !planId.isBlank();
        }

        public boolean isWebhookConfigured() {
            return webhookSecret != null && !webhookSecret.isBlank();
        }
    }
}
