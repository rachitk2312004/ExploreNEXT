package com.explorenext.booking.ai.ranking;

import com.explorenext.booking.ai.dto.PlannerListingCard;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class ListingScoreService {

    private static final double RATING_WEIGHT = 0.25;
    private static final double FEATURED_WEIGHT = 0.20;
    private static final double PRICE_FIT_WEIGHT = 0.25;
    private static final double AVAILABILITY_WEIGHT = 0.15;
    private static final double POPULARITY_WEIGHT = 0.15;

    public double score(PlannerListingCard card, BigDecimal maxBudget) {
        double ratingScore = normalizeRating(card.getRating()) * RATING_WEIGHT;
        double featuredScore = card.isFeatured() ? FEATURED_WEIGHT : 0.0;
        double priceScore = priceFitScore(card.getPriceFrom(), maxBudget) * PRICE_FIT_WEIGHT;
        double availabilityScore = card.isAvailable() ? AVAILABILITY_WEIGHT : 0.0;
        double popularityScore = popularityScore(card.getReviewCount()) * POPULARITY_WEIGHT;
        return ratingScore + featuredScore + priceScore + availabilityScore + popularityScore;
    }

    private double normalizeRating(Double rating) {
        if (rating == null || rating <= 0) {
            return 0.0;
        }
        return Math.min(rating / 5.0, 1.0);
    }

    private double priceFitScore(BigDecimal priceFrom, BigDecimal maxBudget) {
        if (priceFrom == null || maxBudget == null || maxBudget.signum() <= 0) {
            return 0.5;
        }
        if (priceFrom.compareTo(maxBudget) > 0) {
            return 0.0;
        }
        BigDecimal headroom = maxBudget.subtract(priceFrom);
        return headroom.divide(maxBudget, 4, RoundingMode.HALF_UP).doubleValue();
    }

    private double popularityScore(Long reviewCount) {
        long count = reviewCount == null ? 0L : reviewCount;
        if (count <= 0) {
            return 0.0;
        }
        double normalized = Math.log10(count + 1.0) / Math.log10(10_001.0);
        return Math.min(normalized, 1.0);
    }
}
