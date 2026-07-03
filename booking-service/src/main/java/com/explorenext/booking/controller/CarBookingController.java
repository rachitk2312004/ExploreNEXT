package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.CarBookingRequest;
import com.explorenext.booking.dto.request.PropertyReviewRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.CarBookingService;
import com.explorenext.booking.service.CarReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Car Bookings (Guest)", description = "Guest car bookings and reviews")
public class CarBookingController {

    private final CarBookingService bookingService;
    private final CarReviewService reviewService;

    @PostMapping("/api/v1/car-bookings")
    @Operation(summary = "Reserve a car")
    public ResponseEntity<ApiResponse<CarBookingResponse>> book(@Valid @RequestBody CarBookingRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Booked", bookingService.book(req)));
    }

    @GetMapping("/api/v1/car-bookings/mine")
    @Operation(summary = "List my car bookings")
    public ResponseEntity<ApiResponse<PageResponse<CarBookingResponse>>> mine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.myBookings(page, size)));
    }

    @PostMapping("/api/v1/car-bookings/{id}/cancel")
    @Operation(summary = "Cancel a booking")
    public ResponseEntity<ApiResponse<CarBookingResponse>> cancel(@PathVariable UUID id,
                                                                   @RequestParam(required = false) String reason) {
        return ResponseEntity.ok(ApiResponse.success("Cancelled", bookingService.cancel(id, reason)));
    }

    @PostMapping("/api/v1/car-reviews/operators/{operatorId}")
    @Operation(summary = "Review a car rental operator")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> review(@PathVariable UUID operatorId,
                                                                      @Valid @RequestBody PropertyReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Review posted",
                reviewService.create(SecurityUtils.currentUserId(), null, operatorId, req)));
    }
}
