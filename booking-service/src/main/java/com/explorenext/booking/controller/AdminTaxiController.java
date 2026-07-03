package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HotelStatusUpdateRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.service.TaxiBookingService;
import com.explorenext.booking.service.TaxiOperatorService;
import com.explorenext.booking.service.TaxiReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/taxis")
@RequiredArgsConstructor
@Tag(name = "Admin Taxis", description = "Admin moderation: approve, reject, suspend, restore, and view taxi operators")
public class AdminTaxiController {

    private final TaxiOperatorService operatorService;
    private final TaxiBookingService bookingService;
    private final TaxiReviewService reviewService;

    @GetMapping
    @Operation(summary = "List taxi operators by status for moderation")
    public ResponseEntity<ApiResponse<PageResponse<TaxiOperatorResponse>>> list(
            @RequestParam(required = false) PropertyStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Operators", operatorService.adminList(status, page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "View an operator with fleet counts, profile, and policies")
    public ResponseEntity<ApiResponse<TaxiOperatorResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Operator", operatorService.adminGet(id)));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve an operator")
    public ResponseEntity<ApiResponse<TaxiOperatorResponse>> approve(@PathVariable UUID id,
                                                                     @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Approved",
                operatorService.adminModerate(id, PropertyStatus.APPROVED, note)));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject an operator with a reason")
    public ResponseEntity<ApiResponse<TaxiOperatorResponse>> reject(@PathVariable UUID id,
                                                                    @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Rejected",
                operatorService.adminModerate(id, PropertyStatus.REJECTED, req.getNote())));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspend a live operator")
    public ResponseEntity<ApiResponse<TaxiOperatorResponse>> suspend(@PathVariable UUID id,
                                                                     @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Suspended",
                operatorService.adminModerate(id, PropertyStatus.SUSPENDED, note)));
    }

    @PostMapping("/{id}/restore")
    @Operation(summary = "Restore a suspended operator")
    public ResponseEntity<ApiResponse<TaxiOperatorResponse>> restore(@PathVariable UUID id,
                                                                     @RequestBody(required = false) HotelStatusUpdateRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Restored", operatorService.adminRestore(id, note)));
    }

    @GetMapping("/{id}/bookings")
    @Operation(summary = "View an operator's rides")
    public ResponseEntity<ApiResponse<PageResponse<TaxiBookingResponse>>> bookings(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Rides", bookingService.operatorBookings(id, page, size)));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "View an operator's reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }
}
