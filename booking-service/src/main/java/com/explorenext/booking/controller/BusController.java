package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.BusFareQuoteRequest;
import com.explorenext.booking.dto.request.BusSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.service.BusBookingService;
import com.explorenext.booking.service.BusReviewService;
import com.explorenext.booking.service.BusSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/buses")
@RequiredArgsConstructor
@Tag(name = "Buses (Public)", description = "Guest-facing bus search, trips, fare quote, and reviews")
public class BusController {

    private final BusSearchService searchService;
    private final BusBookingService bookingService;
    private final BusReviewService reviewService;

    @GetMapping("/search")
    @Operation(summary = "Search scheduled bus trips")
    public ResponseEntity<ApiResponse<PageResponse<BusTripResponse>>> searchTrips(@ModelAttribute BusSearchRequest req) {
        if (req.getSize() <= 0) req.setSize(12);
        return ResponseEntity.ok(ApiResponse.success("Trips", searchService.searchTrips(req)));
    }

    @GetMapping("/operators/search")
    @Operation(summary = "Search bus operators")
    public ResponseEntity<ApiResponse<PageResponse<BusOperatorSummaryResponse>>> searchOperators(@ModelAttribute BusSearchRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Operators", searchService.searchOperators(req)));
    }

    @GetMapping("/operators/{id}")
    @Operation(summary = "Operator detail with routes and fleet")
    public ResponseEntity<ApiResponse<BusOperatorDetailResponse>> operatorDetail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Operator", searchService.operatorDetail(id)));
    }

    @GetMapping("/trips/{id}")
    @Operation(summary = "Trip detail with seat map")
    public ResponseEntity<ApiResponse<BusTripDetailResponse>> tripDetail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Trip", searchService.tripDetail(id)));
    }

    @PostMapping("/quote")
    @Operation(summary = "Fare quote for selected seats")
    public ResponseEntity<ApiResponse<BusFareQuoteResponse>> quote(@Valid @RequestBody BusFareQuoteRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Quote", bookingService.quote(req)));
    }

    @GetMapping("/operators/{id}/reviews")
    @Operation(summary = "List operator reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }
}
