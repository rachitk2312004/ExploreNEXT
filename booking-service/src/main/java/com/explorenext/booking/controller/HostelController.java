package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HostelQuoteRequest;
import com.explorenext.booking.dto.request.HostelSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.service.AmenityService;
import com.explorenext.booking.service.HostelBookingService;
import com.explorenext.booking.service.HostelReviewService;
import com.explorenext.booking.service.HostelSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/hostels")
@RequiredArgsConstructor
@Tag(name = "Hostels (Public)", description = "Guest-facing hostel search, detail, pricing, reviews, and amenity catalog")
public class HostelController {

    private final HostelSearchService searchService;
    private final HostelBookingService bookingService;
    private final HostelReviewService reviewService;
    private final AmenityService amenityService;

    @GetMapping("/amenities")
    @Operation(summary = "Master amenity catalog used by hostel forms and filters")
    public ResponseEntity<ApiResponse<List<AmenityResponse>>> amenities() {
        return ResponseEntity.ok(ApiResponse.success("Amenities", amenityService.list()));
    }

    @GetMapping("/search")
    @Operation(summary = "Search hostels with filters, sorting, and pagination")
    public ResponseEntity<ApiResponse<PageResponse<HostelSummaryResponse>>> search(@ModelAttribute HostelSearchRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Results", searchService.search(req)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Guest hostel page: details, dorms, private rooms, reviews, rating")
    public ResponseEntity<ApiResponse<HostelDetailResponse>> detail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Hostel", searchService.detail(id)));
    }

    @PostMapping("/quote")
    @Operation(summary = "Live pricing breakdown for dorm beds or a private room")
    public ResponseEntity<ApiResponse<PriceBreakdownResponse>> quote(@Valid @RequestBody HostelQuoteRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Quote", bookingService.quote(req)));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "List a hostel's reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }
}
