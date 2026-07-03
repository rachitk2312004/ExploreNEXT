package com.explorenext.booking.ai.dto;

import com.explorenext.booking.platform.enums.PlatformEntityType;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlannerListingCard {
    private PlatformEntityType entityType;
    private UUID entityId;
    private String name;
    private String subtitle;
    private String city;
    private Double rating;
    private Long reviewCount;
    private BigDecimal priceFrom;
    private String currency;
    private boolean featured;
    private Double score;
    private boolean available;
    private String coverImageUrl;
    private String detailPath;
}
