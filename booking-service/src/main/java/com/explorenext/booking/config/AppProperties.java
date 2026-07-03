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
    }
}
