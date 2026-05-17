package com.explorenext.social.controller;

import com.explorenext.social.dto.request.CreateVerifiedReviewRequest;
import com.explorenext.social.dto.response.ApiResponse;
import com.explorenext.social.dto.response.VerifiedReviewResponse;
import com.explorenext.social.security.SecurityUtils;
import com.explorenext.social.service.VerifiedReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final VerifiedReviewService verifiedReviewService;

    @PostMapping("/verified")
    public ResponseEntity<ApiResponse<VerifiedReviewResponse>> submit(
            @Valid @RequestBody CreateVerifiedReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Review submitted",
                verifiedReviewService.submit(SecurityUtils.currentUserId(), request)));
    }

    @GetMapping("/places/{placeId}")
    public ResponseEntity<ApiResponse<List<VerifiedReviewResponse>>> byPlace(@PathVariable UUID placeId) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", verifiedReviewService.byPlace(placeId)));
    }

    @GetMapping("/places/slug/{slug}")
    public ResponseEntity<ApiResponse<List<VerifiedReviewResponse>>> bySlug(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", verifiedReviewService.byPlaceSlug(slug)));
    }
}
