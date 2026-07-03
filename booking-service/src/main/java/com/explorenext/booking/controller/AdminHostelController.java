package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HotelStatusUpdateRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.service.HostelBookingService;
import com.explorenext.booking.service.HostelReviewService;
import com.explorenext.booking.service.HostelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/hostels")
@RequiredArgsConstructor
@Tag(name = "Admin Hostels", description = "Admin moderation: approve, reject, suspend, restore, and view hostel inventory")
public class AdminHostelController {

    private final HostelService hostelService;
    private final HostelBookingService bookingService;
    private final HostelReviewService reviewService;

    @GetMapping
    @Operation(summary = "List hostels by status for moderation")
    public ResponseEntity<ApiResponse<PageResponse<HostelResponse>>> list(
            @RequestParam(required = false) PropertyStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Hostels", hostelService.adminList(status, page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "View a hostel with dorms, beds, and rooms (inventory) and images")
    public ResponseEntity<ApiResponse<HostelResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Hostel", hostelService.adminGet(id)));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a hostel")
    public ResponseEntity<ApiResponse<HostelResponse>> approve(@PathVariable UUID id,
                                                               @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Approved",
                hostelService.adminModerate(id, PropertyStatus.APPROVED, note)));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a hostel with a reason")
    public ResponseEntity<ApiResponse<HostelResponse>> reject(@PathVariable UUID id,
                                                              @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Rejected",
                hostelService.adminModerate(id, PropertyStatus.REJECTED, req.getNote())));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspend a live hostel")
    public ResponseEntity<ApiResponse<HostelResponse>> suspend(@PathVariable UUID id,
                                                               @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Suspended",
                hostelService.adminModerate(id, PropertyStatus.SUSPENDED, note)));
    }

    @PostMapping("/{id}/restore")
    @Operation(summary = "Restore a suspended hostel")
    public ResponseEntity<ApiResponse<HostelResponse>> restore(@PathVariable UUID id,
                                                               @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Restored", hostelService.adminRestore(id, note)));
    }

    @GetMapping("/{id}/bookings")
    @Operation(summary = "View a hostel's bookings")
    public ResponseEntity<ApiResponse<PageResponse<HostelBookingResponse>>> bookings(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.hostelBookings(id, page, size)));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "View a hostel's reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }
}
