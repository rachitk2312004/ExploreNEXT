package com.explorenext.booking.ai.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlannerSearchResponse {
    @Builder.Default
    private List<PlannerListingCard> accommodations = new ArrayList<>();
    @Builder.Default
    private List<PlannerListingCard> transport = new ArrayList<>();
    private PlannerSuggestedCoupon suggestedCoupon;
}
