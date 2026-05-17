package com.explorenext.place.controller;

import com.explorenext.place.dto.request.*;
import com.explorenext.place.dto.response.*;
import com.explorenext.place.security.SecurityUtils;
import com.explorenext.place.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/places")
@RequiredArgsConstructor
@Tag(name = "Places")
public class PlaceController {

    private final PlaceService placeService;
    private final PlaceSearchService searchService;
    private final CloudinaryMediaService mediaService;
    private final ReviewService reviewService;

    @GetMapping("/search")
    @Operation(summary = "Search and filter places (dynamic category + location)")
    public ResponseEntity<ApiResponse<PageResponse<PlaceCardResponse>>> search(@ModelAttribute PlaceSearchRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Places retrieved", searchService.search(req)));
    }

    @GetMapping("/trending")
    public ResponseEntity<ApiResponse<java.util.List<PlaceCardResponse>>> trending(@RequestParam(required = false) String city) {
        return ResponseEntity.ok(ApiResponse.success("Trending places", searchService.trending(city)));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<PlaceDetailResponse>> getBySlug(
            @PathVariable String slug,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng) {
        return ResponseEntity.ok(ApiResponse.success("Place details", placeService.getBySlug(slug, lat, lng)));
    }

    @PostMapping("/submit")
    public ResponseEntity<ApiResponse<PlaceCardResponse>> submit(@Valid @RequestBody SubmitPlaceRequest req) {
        boolean premium = SecurityUtils.hasRole("SUBSCRIBED_USER");
        var card = placeService.submit(req, SecurityUtils.currentUserId(), premium);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Place submitted for review", card));
    }

    @PostMapping(value = "/{placeId}/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Void>> uploadMedia(
            @PathVariable UUID placeId,
            @RequestParam MultipartFile file,
            @RequestParam(defaultValue = "0") int order) {
        mediaService.upload(placeId, file, order);
        return ResponseEntity.ok(ApiResponse.success("Media uploaded", null));
    }

    @PostMapping("/{placeId}/reviews")
    public ResponseEntity<ApiResponse<ReviewResponse>> addReview(
            @PathVariable UUID placeId,
            @Valid @RequestBody CreateReviewRequest req) {
        boolean premium = SecurityUtils.hasRole("SUBSCRIBED_USER");
        var review = reviewService.create(placeId, req, SecurityUtils.currentUserId(), premium);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Review submitted for moderation", review));
    }
}
