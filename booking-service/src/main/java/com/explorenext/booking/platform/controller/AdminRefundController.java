package com.explorenext.booking.platform.controller;

import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.platform.dto.RefundDecisionRequest;
import com.explorenext.booking.platform.dto.RefundResponse;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.service.RefundService;
import com.explorenext.booking.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/refunds")
@RequiredArgsConstructor
@Tag(name = "Refunds (Admin)", description = "Approve, reject and complete refund requests")
public class AdminRefundController {
    private final RefundService refundService;

    @GetMapping
    @Operation(summary = "List refund requests by status (defaults to REQUESTED)")
    public ResponseEntity<ApiResponse<PageResponse<RefundResponse>>> list(
            @RequestParam(required = false) RefundStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Refunds", refundService.adminList(status, page, size)));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a refund (optional amount override for partial refunds)")
    public ResponseEntity<ApiResponse<RefundResponse>> approve(
            @PathVariable UUID id, @RequestBody(required = false) RefundDecisionRequest req) {
        String note = req == null ? null : req.getNote();
        return ResponseEntity.ok(ApiResponse.success("Refund approved",
                refundService.approve(id, SecurityUtils.currentUserId(), note, req == null ? null : req.getAmount())));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a refund request")
    public ResponseEntity<ApiResponse<RefundResponse>> reject(
            @PathVariable UUID id, @RequestBody(required = false) RefundDecisionRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Refund rejected",
                refundService.reject(id, SecurityUtils.currentUserId(), req == null ? null : req.getNote())));
    }

    @PostMapping("/{id}/complete")
    @Operation(summary = "Mark an approved refund as completed (money disbursed)")
    public ResponseEntity<ApiResponse<RefundResponse>> complete(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Refund completed",
                refundService.complete(id, SecurityUtils.currentUserId())));
    }
}
