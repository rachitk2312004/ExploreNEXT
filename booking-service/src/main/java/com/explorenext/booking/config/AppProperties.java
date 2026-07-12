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
    private HotelProperties hotel = new HotelProperties();
    private ReviewProperties review = new ReviewProperties();
    private RefundProperties refund = new RefundProperties();
    private TaxiProperties taxi = new TaxiProperties();
    /** Shared secret for service-to-service calls (e.g. social → booking eligibility). */
    private String internalServiceKey = "explorenext-internal-dev";
    /** Base URL of auth-service (used for internal user activation calls). */
    private String authServiceBaseUrl = "http://localhost:8080";
    /** Base URL of notification-service (async push / inbox ingest). */
    private String notificationServiceBaseUrl = "http://localhost:8085";
    private NotificationOutboxProperties notificationOutbox = new NotificationOutboxProperties();
    private AuthServiceProperties authService = new AuthServiceProperties();
    private PaymentProperties payment = new PaymentProperties();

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
    public static class AuthServiceProperties {
        private boolean entitlementCheckEnabled = true;
        private long entitlementCacheTtlSeconds = 60;
    }

    @Getter
    @Setter
    public static class PaymentProperties {
        /** Default gateway when the client omits provider (MOCK | RAZORPAY | STRIPE | PAYPAL). */
        private String provider = "RAZORPAY";
        /** Minutes a pending checkout may wait before auto-expiry and inventory release. */
        private Integer checkoutTimeoutMinutes = 15;
        private RazorpayProperties razorpay = new RazorpayProperties();
        /** Partner withdrawal rail (DISABLED | MOCK | RAZORPAYX). MOCK is non-prod only. */
        private PayoutProperties payout = new PayoutProperties();
    }

    @Getter
    @Setter
    public static class PayoutProperties {
        /**
         * Active payout rail. Production must use DISABLED until a real rail is production-ready.
         * MOCK / MOCK_BANK are refused at startup under the {@code prod} profile.
         */
        private String provider = "MOCK";
    }

    @Getter
    @Setter
    public static class RazorpayProperties {
        private String keyId = "";
        private String keySecret = "";
        private String webhookSecret = "";

        public boolean isConfigured() {
            return keyId != null && !keyId.isBlank()
                    && keySecret != null && !keySecret.isBlank();
        }

        public boolean isWebhookConfigured() {
            return webhookSecret != null && !webhookSecret.isBlank();
        }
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

    /** Pricing / fee configuration applied by the hotel pricing engine. */
    @Getter
    @Setter
    public static class HotelProperties {
        /** GST percent applied on the taxable room subtotal. */
        private java.math.BigDecimal gstPercent = new java.math.BigDecimal("12");
        /** Platform fee percent applied on the room subtotal. */
        private java.math.BigDecimal platformFeePercent = new java.math.BigDecimal("5");
        /** Flat service fee per booking. */
        private java.math.BigDecimal serviceFee = new java.math.BigDecimal("0");
        /** Per-room/date inventory at or below which a low-inventory notice fires. */
        private int lowInventoryThreshold = 2;
        /** Minutes a PENDING booking holds inventory before it can expire. */
        private int holdMinutes = 30;
        /** Maximum images allowed per hotel or room. */
        private int maxImagesPerOwner = 20;
    }

    /** Reusable review settings shared by all verticals. */
    @Getter
    @Setter
    public static class ReviewProperties {
        /** Hours after creation during which a guest may edit/delete their review. */
        private int editWindowHours = 168;
        /** Maximum photos a guest may attach to a review. */
        private int maxPhotos = 6;
    }

    /** Transport (taxi/bus/bike/car) fare + scheduling configuration. */
    @Getter
    @Setter
    public static class TaxiProperties {
        /** GST percent applied on the ride fare (transport rate). */
        private java.math.BigDecimal gstPercent = new java.math.BigDecimal("5");
        /** Platform fee percent applied on the ride fare. */
        private java.math.BigDecimal platformFeePercent = new java.math.BigDecimal("5");
        /** Minutes a "ride now" REQUESTED ride waits for acceptance before auto-cancelling. */
        private int requestExpiryMinutes = 15;
        /** Buffer minutes added around a ride window when checking vehicle/driver conflicts. */
        private int assignmentBufferMinutes = 30;
        /** Assumed trip length (minutes) for conflict windows when an ETA is unknown. */
        private int defaultRideMinutes = 60;
        /** Free waiting minutes before the per-minute waiting charge starts (informational). */
        private int freeWaitingMinutes = 5;
    }

    /** Reusable refund policy thresholds shared by all booking verticals. */
    @Getter
    @Setter
    public static class RefundProperties {
        /** Cancelling at least this many days before check-in yields a full refund. */
        private int fullRefundDaysBefore = 7;
        /** Cancelling at least this many days before check-in yields a partial refund. */
        private int partialRefundDaysBefore = 2;
        /** Percent refunded in the partial window (0-100). */
        private java.math.BigDecimal partialRefundPercent = new java.math.BigDecimal("50");
        /** When true, stale PENDING/PROCESSING platform refunds are reconciled on a schedule. */
        private boolean reconciliationEnabled = true;
        /** Cron for refund reconciliation (default every 15 minutes). */
        private String reconciliationCron = "0 */15 * * * *";
        /** Age threshold before a PENDING/PROCESSING refund is considered stale. */
        private int reconciliationStaleMinutes = 15;
        /**
         * When partner/operator/system cancels and the guest is not at fault,
         * refund the full remaining captured amount (default true).
         */
        private boolean partnerFullCompensation = true;
        private MobilityWindowProperties taxi = MobilityWindowProperties.minutes(60, 15, "50");
        private MobilityWindowProperties bus = MobilityWindowProperties.hours(24, 6, "50");
        private MobilityWindowProperties bike = MobilityWindowProperties.hours(24, 6, "50");
        private MobilityWindowProperties car = MobilityWindowProperties.hours(24, 6, "50");
    }

    /**
     * Time-window refund policy for mobility verticals.
     * {@code unit} is {@code MINUTES} (taxi) or {@code HOURS} (bus/bike/car).
     */
    @Getter
    @Setter
    public static class MobilityWindowProperties {
        private String unit = "HOURS";
        private long fullRefundBefore = 24;
        private long partialRefundBefore = 6;
        private java.math.BigDecimal partialRefundPercent = new java.math.BigDecimal("50");

        public static MobilityWindowProperties hours(long full, long partial, String percent) {
            MobilityWindowProperties p = new MobilityWindowProperties();
            p.unit = "HOURS";
            p.fullRefundBefore = full;
            p.partialRefundBefore = partial;
            p.partialRefundPercent = new java.math.BigDecimal(percent);
            return p;
        }

        public static MobilityWindowProperties minutes(long full, long partial, String percent) {
            MobilityWindowProperties p = new MobilityWindowProperties();
            p.unit = "MINUTES";
            p.fullRefundBefore = full;
            p.partialRefundBefore = partial;
            p.partialRefundPercent = new java.math.BigDecimal(percent);
            return p;
        }
    }
}