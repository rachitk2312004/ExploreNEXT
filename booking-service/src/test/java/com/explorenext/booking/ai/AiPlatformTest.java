package com.explorenext.booking.ai;

import com.explorenext.booking.ai.ranking.ListingScoreService;
import com.explorenext.booking.ai.dto.PlannerListingCard;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AiPlatformTest {

    private final ListingScoreService scorer = new ListingScoreService();

    @Test
    void listingScore_favorsHighRatingAndFeatured() {
        PlannerListingCard featured = card(4.8, 120, true, BigDecimal.valueOf(3000));
        PlannerListingCard plain = card(3.5, 20, false, BigDecimal.valueOf(3000));
        BigDecimal budget = BigDecimal.valueOf(5000);
        assertTrue(scorer.score(featured, budget) > scorer.score(plain, budget));
    }

    @Test
    void listingScore_favorsPriceUnderBudget() {
        PlannerListingCard cheap = card(4.0, 50, false, BigDecimal.valueOf(2000));
        PlannerListingCard expensive = card(4.0, 50, false, BigDecimal.valueOf(4800));
        BigDecimal budget = BigDecimal.valueOf(5000);
        assertTrue(scorer.score(cheap, budget) > scorer.score(expensive, budget));
    }

    private static PlannerListingCard card(double rating, int reviews, boolean featured, BigDecimal price) {
        return PlannerListingCard.builder()
                .entityType(PlatformEntityType.HOTEL)
                .entityId(UUID.randomUUID())
                .name("Test Hotel")
                .rating(rating)
                .reviewCount((long) reviews)
                .featured(featured)
                .priceFrom(price)
                .available(true)
                .build();
    }
}
