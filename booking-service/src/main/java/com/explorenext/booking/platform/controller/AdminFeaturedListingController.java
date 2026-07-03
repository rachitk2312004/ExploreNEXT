package com.explorenext.booking.platform.controller;

import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.platform.dto.FeatureListingRequest;
import com.explorenext.booking.platform.dto.FeaturedListingResponse;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.FeaturedListingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/featured")
@RequiredArgsConstructor
@Tag(name = "Featured Listings (Admin)", description = "Reusable promotion controls for any platform listing")
public class AdminFeaturedListingController {
    private final FeaturedListingService featuredService;

    @GetMapping
    @Operation(summary = "List active featured listings for an entity type")
    public ResponseEntity<ApiResponse<List<FeaturedListingResponse>>> list(
            @RequestParam PlatformEntityType entityType) {
        return ResponseEntity.ok(ApiResponse.success("Featured listings", featuredService.listActive(entityType)));
    }

    @PostMapping
    @Operation(summary = "Feature a listing (create/refresh) with optional expiry and priority")
    public ResponseEntity<ApiResponse<FeaturedListingResponse>> feature(@Valid @RequestBody FeatureListingRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Listing featured",
                featuredService.feature(req.getEntityType(), req.getEntityId(), req.getFeaturedUntil(), req.getPriority())));
    }

    @PostMapping("/extend")
    @Operation(summary = "Extend the feature window for a listing")
    public ResponseEntity<ApiResponse<FeaturedListingResponse>> extend(@Valid @RequestBody FeatureListingRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Feature extended",
                featuredService.extend(req.getEntityType(), req.getEntityId(), req.getFeaturedUntil())));
    }

    @DeleteMapping
    @Operation(summary = "Remove the featured flag from a listing")
    public ResponseEntity<ApiResponse<FeaturedListingResponse>> remove(
            @RequestParam PlatformEntityType entityType,
            @RequestParam UUID entityId) {
        return ResponseEntity.ok(ApiResponse.success("Listing unfeatured",
                featuredService.removeFeature(entityType, entityId)));
    }
}
