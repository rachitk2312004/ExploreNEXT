package com.explorenext.trip.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private JwtProperties jwt = new JwtProperties();
    private CloudinaryProperties cloudinary = new CloudinaryProperties();
    private String placeServiceBaseUrl = "http://localhost:8081";
    private String bookingServiceBaseUrl = "http://localhost:8083";
    private String openWeatherApiKey = "";
    private String googleMapsApiKey = "";
    private String internalServiceKey = "explorenext-internal-dev";
    /** Base URL of notification-service (async push / inbox ingest). */
    private String notificationServiceBaseUrl = "http://localhost:8085";
    /** Cron for upcoming-trip reminder job (default 09:00 daily). */
    private String tripReminderCron = "0 0 9 * * *";
    private NotificationOutboxProperties notificationOutbox = new NotificationOutboxProperties();
    private AuthServiceProperties authService = new AuthServiceProperties();
    private BudgetProperties budget = new BudgetProperties();
    private AiProperties ai = new AiProperties();
    private EmergencyProperties emergency = new EmergencyProperties();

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
    public static class BudgetProperties {
        private BigDecimal foodPerPersonPerDay = new BigDecimal("800");
        /** Per-person per-night for budget tier (4–8 bed dorms / partner shared rooms). */
        private BigDecimal stayPerPersonPerNightLow = new BigDecimal("700");
        private BigDecimal stayPerNightMedium = new BigDecimal("2500");
        private BigDecimal stayPerNightLuxury = new BigDecimal("6000");
        private BigDecimal localTransportPerKm = new BigDecimal("8");
        private BigDecimal fuelCostPerKm = new BigDecimal("8");
        private int emergencyBufferPercent = 10;
    }

    @Getter
    @Setter
    public static class AiProperties {
        /** MOCK | OPENAI | GEMINI | CLAUDE — MOCK is non-prod only. */
        private String provider = "MOCK";
        private int timeoutMs = 30000;
        private int maxTokens = 1024;
        private OpenAiProperties openai = new OpenAiProperties();
    }

    @Getter
    @Setter
    public static class OpenAiProperties {
        private String apiKey = "";
        private String baseUrl = "https://api.openai.com/v1";
        private String model = "gpt-4o-mini";

        public boolean isConfigured() {
            return apiKey != null && !apiKey.isBlank();
        }
    }

    @Getter
    @Setter
    public static class EmergencyProperties {
        /** GOOGLE_PLACES | DISABLED */
        private String provider = "GOOGLE_PLACES";
        private int searchRadiusMeters = 8000;
        private int maxResults = 8;
        private int cacheTtlHours = 24;
        private int timeoutMs = 12000;
        /** Override for tests (MockWebServer). Leave empty in real deployments. */
        private String placesApiBaseUrl = "";
        /**
         * Country-code → official helplines (never invent numbers).
         * Keys are ISO-3166 alpha-2 (e.g. IN).
         */
        private Map<String, List<HelplineProperties>> helplines = defaultHelplines();

        private static Map<String, List<HelplineProperties>> defaultHelplines() {
            Map<String, List<HelplineProperties>> map = new LinkedHashMap<>();
            List<HelplineProperties> india = new ArrayList<>();
            india.add(helpline("National Emergency Number", "112"));
            india.add(helpline("Police", "100"));
            india.add(helpline("Fire", "101"));
            india.add(helpline("Ambulance", "108"));
            map.put("IN", india);
            return map;
        }

        private static HelplineProperties helpline(String name, String number) {
            HelplineProperties h = new HelplineProperties();
            h.setName(name);
            h.setNumber(number);
            return h;
        }
    }

    @Getter
    @Setter
    public static class HelplineProperties {
        private String name;
        private String number;
    }
}
