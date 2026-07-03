package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.BusBookingRequest;
import com.explorenext.booking.dto.request.PropertyReviewRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.BusBookingService;
import com.explorenext.booking.service.BusReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Bus Bookings (Guest)", description = "Guest bus bookings and reviews")
public class BusBookingController {

    private final BusBookingService bookingService;
    private final BusReviewService reviewService;

    @PostMapping("/api/v1/bus-bookings")
    @Operation(summary = "Book seats on a trip")
    public ResponseEntity<ApiResponse<BusBookingResponse>> book(@Valid @RequestBody BusBookingRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Booked", bookingService.book(req)));
    }

    @GetMapping("/api/v1/bus-bookings/mine")
    @Operation(summary = "List my bus bookings")
    public ResponseEntity<ApiResponse<PageResponse<BusBookingResponse>>> mine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.myBookings(page, size)));
    }

    @PostMapping("/api/v1/bus-bookings/{id}/cancel")
    @Operation(summary = "Cancel a booking")
    public ResponseEntity<ApiResponse<BusBookingResponse>> cancel(@PathVariable UUID id,
                                                                @RequestParam(required = false) String reason) {
        return ResponseEntity.ok(ApiResponse.success("Cancelled", bookingService.cancel(id, reason)));
    }

    @PostMapping("/api/v1/bus-reviews/operators/{operatorId}")
    @Operation(summary = "Review a bus operator")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> review(@PathVariable UUID operatorId,
                                                                      @Valid @RequestBody PropertyReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Review posted",
                reviewService.create(SecurityUtils.currentUserId(), null, operatorId, req)));
    }
}
