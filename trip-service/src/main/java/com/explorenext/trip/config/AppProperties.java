package com.explorenext.trip.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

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
    private BudgetProperties budget = new BudgetProperties();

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
}
