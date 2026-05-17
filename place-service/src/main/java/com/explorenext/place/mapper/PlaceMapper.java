package com.explorenext.place.mapper;

import com.explorenext.place.dto.response.*;
import com.explorenext.place.entity.*;
import com.explorenext.place.enums.MediaType;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class PlaceMapper {

    public PlaceCardResponse toCard(Place p, Double distanceKm) {
        String cover = p.getMedia().stream()
                .filter(m -> !m.isDeleted())
                .min(Comparator.comparingInt(PlaceMedia::getDisplayOrder))
                .map(PlaceMedia::getMediaUrl).orElse(null);
        boolean free = p.getTicket() != null && p.getTicket().isFreeEntry();
        boolean hasVideo = p.getMedia().stream()
                .anyMatch(m -> !m.isDeleted() && m.getMediaType() == MediaType.VIDEO);
        return PlaceCardResponse.builder()
                .id(p.getId()).name(p.getName()).slug(p.getSlug())
                .shortDescription(p.getShortDescription())
                .city(p.getCity()).state(p.getState())
                .averageRating(p.getAverageRating()).totalReviews(p.getTotalReviews())
                .categoryNames(p.getCategories().stream().map(Category::getName).toList())
                .coverImageUrl(cover).verified(p.isVerified()).freeEntry(free)
                .distanceKm(distanceKm)
                .latitude(p.getLatitude()).longitude(p.getLongitude())
                .hasVideo(hasVideo)
                .status(p.getStatus() != null ? p.getStatus().name() : null)
                .build();
    }

    public PlaceDetailResponse toDetail(Place p, List<PlaceCardResponse> similar, List<PlaceCardResponse> nearby,
                                        List<ReviewResponse> reviews) {
        return PlaceDetailResponse.builder()
                .id(p.getId()).name(p.getName()).slug(p.getSlug())
                .shortDescription(p.getShortDescription()).fullDescription(p.getFullDescription())
                .address(p.getAddress()).landmark(p.getLandmark())
                .city(p.getCity()).district(p.getDistrict()).state(p.getState()).country(p.getCountry())
                .latitude(p.getLatitude()).longitude(p.getLongitude())
                .googleMapsLink(p.getGoogleMapsLink()).websiteUrl(p.getWebsiteUrl())
                .contactNumber(p.getContactNumber()).verified(p.isVerified())
                .averageRating(p.getAverageRating()).totalReviews(p.getTotalReviews())
                .ratingDistribution(PlaceDetailResponse.RatingDistribution.builder()
                        .r1(p.getRating1()).r2(p.getRating2()).r3(p.getRating3())
                        .r4(p.getRating4()).r5(p.getRating5()).build())
                .categories(p.getCategories().stream().map(this::toCategory).toList())
                .media(p.getMedia().stream().filter(m -> !m.isDeleted()).sorted(Comparator.comparingInt(PlaceMedia::getDisplayOrder))
                        .map(m -> PlaceDetailResponse.MediaResponse.builder()
                                .id(m.getId()).url(m.getMediaUrl()).type(m.getMediaType().name())
                                .thumbnailUrl(m.getThumbnailUrl()).order(m.getDisplayOrder()).build()).toList())
                .timing(mapTiming(p.getTiming())).ticket(mapTicket(p.getTicket()))
                .restriction(mapRestriction(p.getRestriction()))
                .similarPlaces(similar).nearbyPlaces(nearby).reviews(reviews)
                .build();
    }

    public CategoryResponse toCategory(Category c) {
        return CategoryResponse.builder().id(c.getId()).name(c.getName()).slug(c.getSlug())
                .description(c.getDescription()).iconUrl(c.getIconUrl()).active(c.isActive()).build();
    }

    public ReviewResponse toReview(Review r) {
        return ReviewResponse.builder().id(r.getId()).userId(r.getUserId())
                .rating(r.getRating()).title(r.getTitle()).content(r.getContent())
                .status(r.getStatus().name()).createdAt(r.getCreatedAt()).build();
    }

    private PlaceDetailResponse.TimingResponse mapTiming(PlaceTiming t) {
        if (t == null) return null;
        return PlaceDetailResponse.TimingResponse.builder()
                .openingTime(t.getOpeningTime() != null ? t.getOpeningTime().toString() : null)
                .closingTime(t.getClosingTime() != null ? t.getClosingTime().toString() : null)
                .closedDays(t.getClosedDays()).bestVisitTime(t.getBestVisitTime())
                .recommendedDuration(t.getRecommendedDuration()).build();
    }

    private PlaceDetailResponse.TicketResponse mapTicket(PlaceTicket t) {
        if (t == null) return null;
        return PlaceDetailResponse.TicketResponse.builder().freeEntry(t.isFreeEntry()).currency(t.getCurrency())
                .adultPrice(t.getAdultPrice()).childPrice(t.getChildPrice()).build();
    }

    private PlaceDetailResponse.RestrictionResponse mapRestriction(PlaceRestriction r) {
        if (r == null) return null;
        return PlaceDetailResponse.RestrictionResponse.builder()
                .minAge(r.getMinAge()).maxAge(r.getMaxAge()).genderRestriction(r.getGenderRestriction())
                .petsAllowed(r.getPetsAllowed()).accessibilityInfo(r.getAccessibilityInfo()).build();
    }
}
