package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.BikeCategory;
import lombok.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BikeOperatorSummaryResponse {
    private UUID id;
    private String name, baseCity, thumbnailUrl;
    private boolean featured;
    private Double averageRating;
    private long reviewCount;
    private List<BikeCategory> categories;
    private BigDecimal startingRate;
    private int availableBikes;
}
