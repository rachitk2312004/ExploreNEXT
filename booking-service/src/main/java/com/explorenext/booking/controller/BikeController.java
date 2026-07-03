package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.BikeFareQuoteRequest;
import com.explorenext.booking.dto.request.BikeSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.service.BikeBookingService;
import com.explorenext.booking.service.BikeReviewService;
import com.explorenext.booking.service.BikeSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bikes")
@RequiredArgsConstructor
@Tag(name = "Bikes (Public)", description = "Guest-facing bike rental search, detail, fare quote, and reviews")
public class BikeController {

    private final BikeSearchService searchService;
    private final BikeBookingService bookingService;
    private final BikeReviewService reviewService;

    @GetMapping("/search")
    @Operation(summary = "Search available bikes")
    public ResponseEntity<ApiResponse<PageResponse<BikeResponse>>> searchBikes(@ModelAttribute BikeSearchRequest req) {
        if (req.getSize() <= 0) req.setSize(12);
        return ResponseEntity.ok(ApiResponse.success("Bikes", searchService.searchBikes(req)));
    }

    @GetMapping("/operators/search")
    @Operation(summary = "Search bike rental operators")
    public ResponseEntity<ApiResponse<PageResponse<BikeOperatorSummaryResponse>>> searchOperators(@ModelAttribute BikeSearchRequest req) {
        if (req.getSize() <= 0) req.setSize(12);
        return ResponseEntity.ok(ApiResponse.success("Operators", searchService.searchOperators(req)));
    }

    @GetMapping("/operators/{id}")
    @Operation(summary = "Operator detail with fleet")
    public ResponseEntity<ApiResponse<BikeOperatorDetailResponse>> operatorDetail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Operator", searchService.operatorDetail(id)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Bike detail")
    public ResponseEntity<ApiResponse<BikeResponse>> bikeDetail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Bike", searchService.bikeDetail(id)));
    }

    @PostMapping("/quote")
    @Operation(summary = "Fare quote for a rental period")
    public ResponseEntity<ApiResponse<BikeFareQuoteResponse>> quote(@Valid @RequestBody BikeFareQuoteRequest req) {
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
