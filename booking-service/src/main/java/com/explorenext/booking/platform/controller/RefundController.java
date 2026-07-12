package com.explorenext.booking.platform.controller;

import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.platform.dto.RefundRequest;
import com.explorenext.booking.platform.dto.RefundResponse;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.RefundService;
import com.explorenext.booking.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/refunds")
@RequiredArgsConstructor
@Tag(name = "Refunds (Guest)", description = "Reusable refund requests for any booking vertical")
public class RefundController {
    private final RefundService refundService;

    @GetMapping("/quote")
    @Operation(summary = "Preview the policy-computed refundable amount for a booking")
    public ResponseEntity<ApiResponse<?>> quote(
            @RequestParam PlatformEntityType entityType,
            @RequestParam UUID bookingId) {
        return ResponseEntity.ok(ApiResponse.success("Refund quote",
                refundService.preview(entityType, bookingId, SecurityUtils.currentUserId())));
    }

    @PostMapping
    @Operation(summary = "Request a refund for one of your bookings")
    public ResponseEntity<ApiResponse<RefundResponse>> request(@Valid @RequestBody RefundRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Refund requested",
                refundService.request(req.getEntityType(), req.getBookingId(), SecurityUtils.currentUserId(), req.getReason())));
    }

    @GetMapping
    @Operation(summary = "List your refund requests")
    public ResponseEntity<ApiResponse<PageResponse<RefundResponse>>> myRefunds(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Refunds",
                refundService.myRefunds(SecurityUtils.currentUserId(), page, size)));
    }
}
