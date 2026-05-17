package com.explorenext.place.service;

import com.explorenext.place.dto.request.PlaceSearchRequest;
import com.explorenext.place.dto.response.PageResponse;
import com.explorenext.place.dto.response.PlaceCardResponse;
import com.explorenext.place.entity.Place;
import com.explorenext.place.mapper.PlaceMapper;
import com.explorenext.place.repository.PlaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PlaceSearchService {

    private final PlaceRepository placeRepository;
    private final PlaceMapper placeMapper;

    @Transactional(readOnly = true)
    public PageResponse<PlaceCardResponse> search(PlaceSearchRequest req) {
        if (req.getIds() != null && !req.getIds().isEmpty()) {
            List<Place> found = placeRepository.findApprovedByIdInWithDetails(req.getIds());
            List<PlaceCardResponse> cards = found.stream()
                    .map(p -> placeMapper.toCard(p, distanceKm(req.getLat(), req.getLng(), p)))
                    .toList();
            return PageResponse.<PlaceCardResponse>builder()
                    .content(cards)
                    .page(0)
                    .size(cards.size())
                    .totalElements(cards.size())
                    .totalPages(1)
                    .last(true)
                    .build();
        }

        List<String> slugs = req.getCategories() != null ? req.getCategories() : List.of();
        int categoryCount = slugs.isEmpty() ? 0 : slugs.size();
        List<String> slugParam = slugs.isEmpty() ? List.of("__none__") : slugs;

        Page<Place> page = placeRepository.searchPlaces(
                emptyToNull(req.getCity()),
                emptyToNull(req.getQ()),
                slugParam,
                categoryCount,
                req.getLat(),
                req.getLng(),
                req.getRadiusKm(),
                req.getMinRating(),
                req.getFreeOnly(),
                req.getFamilyFriendly(),
                PageRequest.of(req.getPage(), Math.min(req.getSize(), 50)));

        List<PlaceCardResponse> cards = page.getContent().stream()
                .map(p -> placeMapper.toCard(p, distanceKm(req.getLat(), req.getLng(), p)))
                .toList();

        return PageResponse.<PlaceCardResponse>builder()
                .content(cards)
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    @Cacheable(value = "trending", key = "#city != null ? #city : 'all'")
    @Transactional(readOnly = true)
    public List<PlaceCardResponse> trending(String city) {
        var req = new PlaceSearchRequest();
        req.setCity(city);
        req.setSize(10);
        return search(req).getContent();
    }

    private String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private Double distanceKm(Double lat, Double lng, Place p) {
        if (lat == null || lng == null) return null;
        double r = 6371;
        double dLat = Math.toRadians(p.getLatitude() - lat);
        double dLng = Math.toRadians(p.getLongitude() - lng);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(p.getLatitude()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
