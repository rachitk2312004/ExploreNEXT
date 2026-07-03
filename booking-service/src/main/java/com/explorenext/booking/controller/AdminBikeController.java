package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HotelStatusUpdateRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.service.BikeOperatorService;
import com.explorenext.booking.service.BikeReviewService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/bikes")
@RequiredArgsConstructor
@Tag(name = "Admin Bikes", description = "Bike rental operator moderation")
public class AdminBikeController {

    private final BikeOperatorService operatorService;
    private final BikeReviewService reviewService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<BikeOperatorResponse>>> list(
            @RequestParam(required = false) PropertyStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Operators", operatorService.adminList(status, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BikeOperatorResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Operator", operatorService.adminGet(id)));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<BikeOperatorResponse>> approve(@PathVariable UUID id,
                                                                      @RequestBody(required = false) HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Approved",
                operatorService.adminModerate(id, PropertyStatus.APPROVED, req == null ? null : req.getNote())));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<BikeOperatorResponse>> reject(@PathVariable UUID id, @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Rejected",
                operatorService.adminModerate(id, PropertyStatus.REJECTED, req.getNote())));
    }

    @PostMapping("/{id}/suspend")
    public ResponseEntity<ApiResponse<BikeOperatorResponse>> suspend(@PathVariable UUID id,
                                                                     @RequestBody(required = false) HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Suspended",
                operatorService.adminModerate(id, PropertyStatus.SUSPENDED, req == null ? null : req.getNote())));
    }

    @PostMapping("/{id}/restore")
    public ResponseEntity<ApiResponse<BikeOperatorResponse>> restore(@PathVariable UUID id,
                                                                      @RequestBody(required = false) HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Restored", operatorService.adminRestore(id, req == null ? null : req.getNote())));
    }

    @GetMapping("/{id}/reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }
}
