package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HotelStatusUpdateRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.service.HotelBookingService;
import com.explorenext.booking.service.HotelService;
import com.explorenext.booking.service.PropertyReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/hotels")
@RequiredArgsConstructor
@Tag(name = "Admin Hotels", description = "Admin moderation: approve, reject, suspend, restore, and view hotel inventory")
public class AdminHotelController {

    private final HotelService hotelService;
    private final HotelBookingService bookingService;
    private final PropertyReviewService reviewService;

    @GetMapping
    @Operation(summary = "List hotels by status for moderation")
    public ResponseEntity<ApiResponse<PageResponse<HotelResponse>>> list(
            @RequestParam(required = false) PropertyStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Hotels", hotelService.adminList(status, page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "View a hotel with rooms (inventory) and images")
    public ResponseEntity<ApiResponse<HotelResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Hotel", hotelService.adminGet(id)));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a hotel")
    public ResponseEntity<ApiResponse<HotelResponse>> approve(@PathVariable UUID id,
                                                              @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Approved",
                hotelService.adminModerate(id, PropertyStatus.APPROVED, note)));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a hotel with a reason")
    public ResponseEntity<ApiResponse<HotelResponse>> reject(@PathVariable UUID id,
                                                             @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Rejected",
                hotelService.adminModerate(id, PropertyStatus.REJECTED, req.getNote())));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspend a live hotel")
    public ResponseEntity<ApiResponse<HotelResponse>> suspend(@PathVariable UUID id,
                                                              @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Suspended",
                hotelService.adminModerate(id, PropertyStatus.SUSPENDED, note)));
    }

    @PostMapping("/{id}/restore")
    @Operation(summary = "Restore a suspended hotel")
    public ResponseEntity<ApiResponse<HotelResponse>> restore(@PathVariable UUID id,
                                                              @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Restored", hotelService.adminRestore(id, note)));
    }

    @GetMapping("/{id}/bookings")
    @Operation(summary = "View a hotel's bookings")
    public ResponseEntity<ApiResponse<PageResponse<HotelBookingResponse>>> bookings(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.hotelBookings(id, page, size)));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "View a hotel's reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }
}
