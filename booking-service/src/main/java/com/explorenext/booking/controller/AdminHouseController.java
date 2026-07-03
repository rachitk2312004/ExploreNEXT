package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HotelStatusUpdateRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.service.HouseBookingService;
import com.explorenext.booking.service.HouseReviewService;
import com.explorenext.booking.service.HouseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/houses")
@RequiredArgsConstructor
@Tag(name = "Admin Houses", description = "Admin moderation: approve, reject, suspend, restore, and view house inventory")
public class AdminHouseController {

    private final HouseService houseService;
    private final HouseBookingService bookingService;
    private final HouseReviewService reviewService;

    @GetMapping
    @Operation(summary = "List houses by status for moderation")
    public ResponseEntity<ApiResponse<PageResponse<HouseResponse>>> list(
            @RequestParam(required = false) PropertyStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Houses", houseService.adminList(status, page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "View a house with images, amenities, and policies")
    public ResponseEntity<ApiResponse<HouseResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("House", houseService.adminGet(id)));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a house")
    public ResponseEntity<ApiResponse<HouseResponse>> approve(@PathVariable UUID id,
                                                              @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Approved",
                houseService.adminModerate(id, PropertyStatus.APPROVED, note)));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a house with a reason")
    public ResponseEntity<ApiResponse<HouseResponse>> reject(@PathVariable UUID id,
                                                             @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Rejected",
                houseService.adminModerate(id, PropertyStatus.REJECTED, req.getNote())));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspend a live house")
    public ResponseEntity<ApiResponse<HouseResponse>> suspend(@PathVariable UUID id,
                                                              @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Suspended",
                houseService.adminModerate(id, PropertyStatus.SUSPENDED, note)));
    }

    @PostMapping("/{id}/restore")
    @Operation(summary = "Restore a suspended house")
    public ResponseEntity<ApiResponse<HouseResponse>> restore(@PathVariable UUID id,
                                                              @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Restored", houseService.adminRestore(id, note)));
    }

    @GetMapping("/{id}/bookings")
    @Operation(summary = "View a house's bookings")
    public ResponseEntity<ApiResponse<PageResponse<HouseBookingResponse>>> bookings(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.houseBookings(id, page, size)));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "View a house's reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }
}
