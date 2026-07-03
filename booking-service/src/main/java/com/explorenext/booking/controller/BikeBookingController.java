package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.BikeBookingRequest;
import com.explorenext.booking.dto.request.PropertyReviewRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.BikeBookingService;
import com.explorenext.booking.service.BikeReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Bike Bookings (Guest)", description = "Guest bike bookings and reviews")
public class BikeBookingController {

    private final BikeBookingService bookingService;
    private final BikeReviewService reviewService;

    @PostMapping("/api/v1/bike-bookings")
    @Operation(summary = "Reserve a bike")
    public ResponseEntity<ApiResponse<BikeBookingResponse>> book(@Valid @RequestBody BikeBookingRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Booked", bookingService.book(req)));
    }

    @GetMapping("/api/v1/bike-bookings/mine")
    @Operation(summary = "List my bike bookings")
    public ResponseEntity<ApiResponse<PageResponse<BikeBookingResponse>>> mine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.myBookings(page, size)));
    }

    @PostMapping("/api/v1/bike-bookings/{id}/cancel")
    @Operation(summary = "Cancel a booking")
    public ResponseEntity<ApiResponse<BikeBookingResponse>> cancel(@PathVariable UUID id,
                                                                   @RequestParam(required = false) String reason) {
        return ResponseEntity.ok(ApiResponse.success("Cancelled", bookingService.cancel(id, reason)));
    }

    @PostMapping("/api/v1/bike-reviews/operators/{operatorId}")
    @Operation(summary = "Review a bike rental operator")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> review(@PathVariable UUID operatorId,
                                                                      @Valid @RequestBody PropertyReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Review posted",
                reviewService.create(SecurityUtils.currentUserId(), null, operatorId, req)));
    }
}
