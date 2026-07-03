package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HostelBookingRequest;
import com.explorenext.booking.dto.request.HotelBookingActionRequest;
import com.explorenext.booking.dto.request.PropertyReviewRequest;
import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.HostelBookingResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PropertyReviewResponse;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.HostelBookingService;
import com.explorenext.booking.service.HostelReviewService;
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
@Tag(name = "Hostel Bookings (Guest)", description = "Guest hostel booking lifecycle and review submission")
public class HostelBookingController {

    private final HostelBookingService bookingService;
    private final HostelReviewService reviewService;

    @PostMapping("/hostel-bookings")
    @Operation(summary = "Book dorm beds or a private room (holds inventory transactionally)")
    public ResponseEntity<ApiResponse<HostelBookingResponse>> create(@Valid @RequestBody HostelBookingRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Booking created",
                bookingService.create(SecurityUtils.currentUserId(), req)));
    }

    @GetMapping("/hostel-bookings")
    @Operation(summary = "List the guest's hostel bookings")
    public ResponseEntity<ApiResponse<PageResponse<HostelBookingResponse>>> myBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings",
                bookingService.myBookings(SecurityUtils.currentUserId(), page, size)));
    }

    @GetMapping("/hostel-bookings/{id}")
    @Operation(summary = "Get one of the guest's bookings")
    public ResponseEntity<ApiResponse<HostelBookingResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Booking",
                bookingService.getForUser(SecurityUtils.currentUserId(), id)));
    }

    @PostMapping("/hostel-bookings/{id}/cancel")
    @Operation(summary = "Cancel the guest's booking (restores inventory)")
    public ResponseEntity<ApiResponse<HostelBookingResponse>> cancel(@PathVariable UUID id,
                                                                     @RequestBody(required = false) HotelBookingActionRequest req) {
        String reason = req == null ? null : req.getReason();
        return ResponseEntity.ok(ApiResponse.success("Cancelled",
                bookingService.cancelByGuest(SecurityUtils.currentUserId(), id, reason)));
    }

    @PostMapping("/hostels/{hostelId}/reviews")
    @Operation(summary = "Create a review (overall + optional sub-ratings + photos) after a completed stay")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> review(@PathVariable UUID hostelId,
                                                                      @Valid @RequestBody PropertyReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Review submitted",
                reviewService.create(SecurityUtils.currentUserId(), null, hostelId, req)));
    }

    @PutMapping("/hostel-reviews/{reviewId}")
    @Operation(summary = "Edit your review while the edit window is open")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> editReview(@PathVariable UUID reviewId,
                                                                          @Valid @RequestBody PropertyReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Review updated",
                reviewService.updateByGuest(SecurityUtils.currentUserId(), reviewId, req)));
    }

    @DeleteMapping("/hostel-reviews/{reviewId}")
    @Operation(summary = "Delete your review while the edit window is open")
    public ResponseEntity<ApiResponse<Void>> deleteReview(@PathVariable UUID reviewId) {
        reviewService.deleteByGuest(SecurityUtils.currentUserId(), reviewId);
        return ResponseEntity.ok(ApiResponse.success("Review deleted", null));
    }
}
