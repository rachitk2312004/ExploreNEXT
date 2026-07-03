package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HotelStatusUpdateRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.service.BusBookingService;
import com.explorenext.booking.service.BusOperatorService;
import com.explorenext.booking.service.BusReviewService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/buses")
@RequiredArgsConstructor
@Tag(name = "Admin Buses", description = "Bus operator moderation")
public class AdminBusController {

    private final BusOperatorService operatorService;
    private final BusBookingService bookingService;
    private final BusReviewService reviewService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<BusOperatorResponse>>> list(
            @RequestParam(required = false) PropertyStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Operators", operatorService.adminList(status, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BusOperatorResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Operator", operatorService.adminGet(id)));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<BusOperatorResponse>> approve(@PathVariable UUID id,
                                                                    @RequestBody(required = false) HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Approved",
                operatorService.adminModerate(id, PropertyStatus.APPROVED, req == null ? null : req.getNote())));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<BusOperatorResponse>> reject(@PathVariable UUID id, @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Rejected",
                operatorService.adminModerate(id, PropertyStatus.REJECTED, req.getNote())));
    }

    @PostMapping("/{id}/suspend")
    public ResponseEntity<ApiResponse<BusOperatorResponse>> suspend(@PathVariable UUID id,
                                                                    @RequestBody(required = false) HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Suspended",
                operatorService.adminModerate(id, PropertyStatus.SUSPENDED, req == null ? null : req.getNote())));
    }

    @PostMapping("/{id}/restore")
    public ResponseEntity<ApiResponse<BusOperatorResponse>> restore(@PathVariable UUID id,
                                                                    @RequestBody(required = false) HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Restored", operatorService.adminRestore(id, req == null ? null : req.getNote())));
    }

    @GetMapping("/{id}/reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }
}
