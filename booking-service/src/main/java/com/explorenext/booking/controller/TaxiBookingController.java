package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HotelBookingActionRequest;
import com.explorenext.booking.dto.request.PropertyReviewRequest;
import com.explorenext.booking.dto.request.TaxiBookingRequest;
import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PropertyReviewResponse;
import com.explorenext.booking.dto.response.TaxiBookingResponse;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.TaxiBookingService;
import com.explorenext.booking.service.TaxiReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Taxi Bookings (Guest)", description = "Guest ride booking lifecycle and operator review submission")
public class TaxiBookingController {

    private final TaxiBookingService bookingService;
    private final TaxiReviewService reviewService;

    @PostMapping("/taxi-bookings")
    @Operation(summary = "Book a taxi ride (now or scheduled)")
    public ResponseEntity<ApiResponse<TaxiBookingResponse>> create(@Valid @RequestBody TaxiBookingRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Ride booked",
                bookingService.create(SecurityUtils.currentUserId(), req)));
    }

    @GetMapping("/taxi-bookings")
    @Operation(summary = "List the guest's rides")
    public ResponseEntity<ApiResponse<PageResponse<TaxiBookingResponse>>> myBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Rides",
                bookingService.myBookings(SecurityUtils.currentUserId(), page, size)));
    }

    @GetMapping("/taxi-bookings/{id}")
    @Operation(summary = "Get one of the guest's rides")
    public ResponseEntity<ApiResponse<TaxiBookingResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Ride",
                bookingService.getForUser(SecurityUtils.currentUserId(), id)));
    }

    @PostMapping("/taxi-bookings/{id}/cancel")
    @Operation(summary = "Cancel the guest's ride")
    public ResponseEntity<ApiResponse<TaxiBookingResponse>> cancel(@PathVariable UUID id,
                                                                   @RequestBody(required = false) HotelBookingActionRequest req) {
        String reason = req == null ? null : req.getReason();
        return ResponseEntity.ok(ApiResponse.success("Cancelled",
                bookingService.cancelByGuest(SecurityUtils.currentUserId(), id, reason)));
    }

    @PostMapping("/taxis/{operatorId}/reviews")
    @Operation(summary = "Review an operator after a completed ride")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> review(@PathVariable UUID operatorId,
                                                                      @Valid @RequestBody PropertyReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Review submitted",
                reviewService.create(SecurityUtils.currentUserId(), null, operatorId, req)));
    }

    @PutMapping("/taxi-reviews/{reviewId}")
    @Operation(summary = "Edit your review while the edit window is open")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> editReview(@PathVariable UUID reviewId,
                                                                          @Valid @RequestBody PropertyReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Review updated",
                reviewService.updateByGuest(SecurityUtils.currentUserId(), reviewId, req)));
    }

    @DeleteMapping("/taxi-reviews/{reviewId}")
    @Operation(summary = "Delete your review while the edit window is open")
    public ResponseEntity<ApiResponse<Void>> deleteReview(@PathVariable UUID reviewId) {
        reviewService.deleteByGuest(SecurityUtils.currentUserId(), reviewId);
        return ResponseEntity.ok(ApiResponse.success("Review deleted", null));
    }
}
