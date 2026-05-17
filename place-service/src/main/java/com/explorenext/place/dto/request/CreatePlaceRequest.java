package com.explorenext.place.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
public class CreatePlaceRequest {
    @NotBlank private String name;
    private String shortDescription;
    private String fullDescription;
    private String address;
    private String landmark;
    @NotBlank private String city;
    private String district;
    private String state;
    @NotBlank private String country = "India";
    private String postalCode;
    @NotNull private Double latitude;
    @NotNull private Double longitude;
    private String googleMapsLink;
    private String websiteUrl;
    private String contactNumber;
    @NotEmpty private List<UUID> categoryIds;
    private TimingRequest timing;
    private TicketRequest ticket;
    private RestrictionRequest restriction;
    private boolean familyFriendly = true;
    private Integer adventureLevel;

    @Data public static class TimingRequest {
        private String openingTime;
        private String closingTime;
        private String closedDays;
        private String bestVisitTime;
        private String recommendedDuration;
    }
    @Data public static class TicketRequest {
        private boolean freeEntry;
        private String currency;
        private BigDecimal adultPrice;
        private BigDecimal childPrice;
        private BigDecimal foreignTouristPrice;
    }
    @Data public static class RestrictionRequest {
        private Integer minAge;
        private Integer maxAge;
        private String genderRestriction;
        private Boolean petsAllowed;
        private String accessibilityInfo;
    }
}
