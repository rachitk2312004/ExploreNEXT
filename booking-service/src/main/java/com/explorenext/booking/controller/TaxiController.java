package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.FareEstimateRequest;
import com.explorenext.booking.dto.request.TaxiSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.service.TaxiBookingService;
import com.explorenext.booking.service.TaxiReviewService;
import com.explorenext.booking.service.TaxiSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/taxis")
@RequiredArgsConstructor
@Tag(name = "Taxis (Public)", description = "Guest-facing taxi operator search, detail, fare estimate, and reviews")
public class TaxiController {

    private final TaxiSearchService searchService;
    private final TaxiBookingService bookingService;
    private final TaxiReviewService reviewService;

    @GetMapping("/search")
    @Operation(summary = "Search taxi operators with filters, sorting, and pagination")
    public ResponseEntity<ApiResponse<PageResponse<TaxiOperatorSummaryResponse>>> search(@ModelAttribute TaxiSearchRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Results", searchService.search(req)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Operator page: profile, bookable fleet, rating, and reviews")
    public ResponseEntity<ApiResponse<TaxiOperatorDetailResponse>> detail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Operator", searchService.detail(id)));
    }

    @PostMapping("/fare-estimate")
    @Operation(summary = "Live fare estimate (route + complete fare breakdown)")
    public ResponseEntity<ApiResponse<FareEstimateResponse>> estimate(@Valid @RequestBody FareEstimateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Estimate", bookingService.estimate(req)));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "List an operator's reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }
}
