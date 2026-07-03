package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.CarFareQuoteRequest;
import com.explorenext.booking.dto.request.CarSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.service.CarBookingService;
import com.explorenext.booking.service.CarReviewService;
import com.explorenext.booking.service.CarSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cars")
@RequiredArgsConstructor
@Tag(name = "Cars (Public)", description = "Guest-facing car rental search, detail, fare quote, and reviews")
public class CarController {

    private final CarSearchService searchService;
    private final CarBookingService bookingService;
    private final CarReviewService reviewService;

    @GetMapping("/search")
    @Operation(summary = "Search available cars")
    public ResponseEntity<ApiResponse<PageResponse<CarResponse>>> searchCars(@ModelAttribute CarSearchRequest req) {
        if (req.getSize() <= 0) req.setSize(12);
        return ResponseEntity.ok(ApiResponse.success("Cars", searchService.searchCars(req)));
    }

    @GetMapping("/operators/search")
    @Operation(summary = "Search car rental operators")
    public ResponseEntity<ApiResponse<PageResponse<CarOperatorSummaryResponse>>> searchOperators(@ModelAttribute CarSearchRequest req) {
        if (req.getSize() <= 0) req.setSize(12);
        return ResponseEntity.ok(ApiResponse.success("Operators", searchService.searchOperators(req)));
    }

    @GetMapping("/operators/{id}")
    @Operation(summary = "Operator detail with fleet")
    public ResponseEntity<ApiResponse<CarOperatorDetailResponse>> operatorDetail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Operator", searchService.operatorDetail(id)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Car detail")
    public ResponseEntity<ApiResponse<CarResponse>> carDetail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Car", searchService.carDetail(id)));
    }

    @PostMapping("/quote")
    @Operation(summary = "Fare estimate for a rental period")
    public ResponseEntity<ApiResponse<CarFareQuoteResponse>> quote(@Valid @RequestBody CarFareQuoteRequest req) {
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
