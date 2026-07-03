package com.explorenext.trip.ai.ranking;

import com.explorenext.trip.ai.integration.PlannerListingCard;
import com.explorenext.trip.ai.integration.PlannerSearchResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class RecommendationRanker {

    public List<PlannerListingCard> rank(List<PlannerListingCard> cards, String prompt, Set<String> keywords) {
        if (cards == null || cards.isEmpty()) {
            return List.of();
        }
        String lowerPrompt = prompt != null ? prompt.toLowerCase(Locale.ROOT) : "";
        List<ScoredCard> scored = new ArrayList<>();
        for (PlannerListingCard card : cards) {
            double score = baseScore(card);
            if (card.getTitle() != null && lowerPrompt.contains(card.getTitle().toLowerCase(Locale.ROOT))) {
                score += 0.3;
            }
            if (card.getCity() != null && lowerPrompt.contains(card.getCity().toLowerCase(Locale.ROOT))) {
                score += 0.15;
            }
            if (keywords != null) {
                for (String kw : keywords) {
                    if (matches(card, kw)) {
                        score += 0.1;
                    }
                }
            }
            if (card.getRating() != null) {
                score += card.getRating() / 10.0;
            }
            scored.add(new ScoredCard(card, BigDecimal.valueOf(score).setScale(4, RoundingMode.HALF_UP)));
        }
        scored.sort(Comparator.comparing(ScoredCard::score).reversed());
        return scored.stream().map(ScoredCard::card).toList();
    }

    public List<PlannerListingCard> flattenAndRank(PlannerSearchResult result, String prompt, Set<String> keywords) {
        List<PlannerListingCard> all = new ArrayList<>();
        if (result.getAccommodations() != null) {
            all.addAll(result.getAccommodations());
        }
        if (result.getTransport() != null) {
            all.addAll(result.getTransport());
        }
        if (result.getActivities() != null) {
            all.addAll(result.getActivities());
        }
        return rank(all, prompt, keywords);
    }

    private static double baseScore(PlannerListingCard card) {
        return 0.5;
    }

    private static boolean matches(PlannerListingCard card, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return false;
        }
        String kw = keyword.toLowerCase(Locale.ROOT);
        return contains(card.getTitle(), kw) || contains(card.getDescription(), kw)
                || contains(card.getCity(), kw);
    }

    private static boolean contains(String value, String kw) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(kw);
    }
    private record ScoredCard(PlannerListingCard card, BigDecimal score) {}
}
