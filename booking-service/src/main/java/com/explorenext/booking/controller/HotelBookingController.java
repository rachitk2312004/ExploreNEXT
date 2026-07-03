package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HotelBookingActionRequest;
import com.explorenext.booking.dto.request.HotelBookingRequest;
import com.explorenext.booking.dto.request.PropertyReviewRequest;
import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.HotelBookingResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PropertyReviewResponse;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.HotelBookingService;
import com.explorenext.booking.service.PropertyReviewService;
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
@Tag(name = "Hotel Bookings (Guest)", description = "Guest hotel booking lifecycle and review submission")
public class HotelBookingController {

    private final HotelBookingService bookingService;
    private final PropertyReviewService reviewService;

    @PostMapping("/hotel-bookings")
    @Operation(summary = "Book a hotel room (holds inventory transactionally)")
    public ResponseEntity<ApiResponse<HotelBookingResponse>> create(@Valid @RequestBody HotelBookingRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Booking created",
                bookingService.create(SecurityUtils.currentUserId(), req)));
    }

    @GetMapping("/hotel-bookings")
    @Operation(summary = "List the guest's hotel bookings")
    public ResponseEntity<ApiResponse<PageResponse<HotelBookingResponse>>> myBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings",
                bookingService.myBookings(SecurityUtils.currentUserId(), page, size)));
    }

    @GetMapping("/hotel-bookings/{id}")
    @Operation(summary = "Get one of the guest's bookings")
    public ResponseEntity<ApiResponse<HotelBookingResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Booking",
                bookingService.getForUser(SecurityUtils.currentUserId(), id)));
    }

    @PostMapping("/hotel-bookings/{id}/cancel")
    @Operation(summary = "Cancel the guest's booking (restores inventory)")
    public ResponseEntity<ApiResponse<HotelBookingResponse>> cancel(@PathVariable UUID id,
                                                                    @RequestBody(required = false) HotelBookingActionRequest req) {
        String reason = req == null ? null : req.getReason();
        return ResponseEntity.ok(ApiResponse.success("Cancelled",
                bookingService.cancelByGuest(SecurityUtils.currentUserId(), id, reason)));
    }

    @PostMapping("/hotels/{hotelId}/reviews")
    @Operation(summary = "Create a review (overall + optional sub-ratings + photos) after a completed stay")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> review(@PathVariable UUID hotelId,
                                                                      @Valid @RequestBody PropertyReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Review submitted",
                reviewService.create(SecurityUtils.currentUserId(), null, hotelId, req)));
    }

    @PutMapping("/hotel-reviews/{reviewId}")
    @Operation(summary = "Edit your review while the edit window is open")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> editReview(@PathVariable UUID reviewId,
                                                                          @Valid @RequestBody PropertyReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Review updated",
                reviewService.updateByGuest(SecurityUtils.currentUserId(), reviewId, req)));
    }

    @DeleteMapping("/hotel-reviews/{reviewId}")
    @Operation(summary = "Delete your review while the edit window is open")
    public ResponseEntity<ApiResponse<Void>> deleteReview(@PathVariable UUID reviewId) {
        reviewService.deleteByGuest(SecurityUtils.currentUserId(), reviewId);
        return ResponseEntity.ok(ApiResponse.success("Review deleted", null));
    }
}
