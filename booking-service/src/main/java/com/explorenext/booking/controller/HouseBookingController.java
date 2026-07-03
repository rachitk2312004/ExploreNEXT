package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HouseBookingRequest;
import com.explorenext.booking.dto.request.HotelBookingActionRequest;
import com.explorenext.booking.dto.request.PropertyReviewRequest;
import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.HouseBookingResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PropertyReviewResponse;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.HouseBookingService;
import com.explorenext.booking.service.HouseReviewService;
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
@Tag(name = "House Bookings (Guest)", description = "Guest homestay booking lifecycle and review submission")
public class HouseBookingController {

    private final HouseBookingService bookingService;
    private final HouseReviewService reviewService;

    @PostMapping("/house-bookings")
    @Operation(summary = "Book an entire house/homestay (holds the dates transactionally)")
    public ResponseEntity<ApiResponse<HouseBookingResponse>> create(@Valid @RequestBody HouseBookingRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Booking created",
                bookingService.create(SecurityUtils.currentUserId(), req)));
    }

    @GetMapping("/house-bookings")
    @Operation(summary = "List the guest's house bookings")
    public ResponseEntity<ApiResponse<PageResponse<HouseBookingResponse>>> myBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings",
                bookingService.myBookings(SecurityUtils.currentUserId(), page, size)));
    }

    @GetMapping("/house-bookings/{id}")
    @Operation(summary = "Get one of the guest's bookings")
    public ResponseEntity<ApiResponse<HouseBookingResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Booking",
                bookingService.getForUser(SecurityUtils.currentUserId(), id)));
    }

    @PostMapping("/house-bookings/{id}/cancel")
    @Operation(summary = "Cancel the guest's booking (releases the dates)")
    public ResponseEntity<ApiResponse<HouseBookingResponse>> cancel(@PathVariable UUID id,
                                                                    @RequestBody(required = false) HotelBookingActionRequest req) {
        String reason = req == null ? null : req.getReason();
        return ResponseEntity.ok(ApiResponse.success("Cancelled",
                bookingService.cancelByGuest(SecurityUtils.currentUserId(), id, reason)));
    }

    @PostMapping("/houses/{houseId}/reviews")
    @Operation(summary = "Create a review (overall + optional sub-ratings + photos) after a completed stay")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> review(@PathVariable UUID houseId,
                                                                      @Valid @RequestBody PropertyReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Review submitted",
                reviewService.create(SecurityUtils.currentUserId(), null, houseId, req)));
    }

    @PutMapping("/house-reviews/{reviewId}")
    @Operation(summary = "Edit your review while the edit window is open")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> editReview(@PathVariable UUID reviewId,
                                                                          @Valid @RequestBody PropertyReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Review updated",
                reviewService.updateByGuest(SecurityUtils.currentUserId(), reviewId, req)));
    }

    @DeleteMapping("/house-reviews/{reviewId}")
    @Operation(summary = "Delete your review while the edit window is open")
    public ResponseEntity<ApiResponse<Void>> deleteReview(@PathVariable UUID reviewId) {
        reviewService.deleteByGuest(SecurityUtils.currentUserId(), reviewId);
        return ResponseEntity.ok(ApiResponse.success("Review deleted", null));
    }
}
