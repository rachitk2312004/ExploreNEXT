package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HouseQuoteRequest;
import com.explorenext.booking.dto.request.HouseSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.service.AmenityService;
import com.explorenext.booking.service.HouseBookingService;
import com.explorenext.booking.service.HouseReviewService;
import com.explorenext.booking.service.HouseSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/houses")
@RequiredArgsConstructor
@Tag(name = "Houses (Public)", description = "Guest-facing house/homestay search, detail, pricing, reviews, and amenity catalog")
public class HouseController {

    private final HouseSearchService searchService;
    private final HouseBookingService bookingService;
    private final HouseReviewService reviewService;
    private final AmenityService amenityService;

    @GetMapping("/amenities")
    @Operation(summary = "Master amenity catalog used by house forms and filters")
    public ResponseEntity<ApiResponse<List<AmenityResponse>>> amenities() {
        return ResponseEntity.ok(ApiResponse.success("Amenities", amenityService.list()));
    }

    @GetMapping("/search")
    @Operation(summary = "Search houses with filters, sorting, and pagination")
    public ResponseEntity<ApiResponse<PageResponse<HouseSummaryResponse>>> search(@ModelAttribute HouseSearchRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Results", searchService.search(req)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Guest house page: details, amenities, reviews, rating")
    public ResponseEntity<ApiResponse<HouseDetailResponse>> detail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("House", searchService.detail(id)));
    }

    @PostMapping("/quote")
    @Operation(summary = "Live pricing breakdown for an entire-property stay")
    public ResponseEntity<ApiResponse<PriceBreakdownResponse>> quote(@Valid @RequestBody HouseQuoteRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Quote", bookingService.quote(req)));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "List a house's reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }
}
