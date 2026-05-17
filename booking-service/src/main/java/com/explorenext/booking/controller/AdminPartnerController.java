package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.PartnerModerationRequest;
import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PartnerResponse;
import com.explorenext.booking.enums.PartnerStatus;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.PartnerService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/partners")
@RequiredArgsConstructor
@Tag(name = "Admin Partners")
public class AdminPartnerController {
    private final PartnerService partnerService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<PartnerResponse>>> list(
            @RequestParam PartnerStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Partners", partnerService.listByStatus(status, page, size)));
    }

    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<PageResponse<PartnerResponse>>> pending(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Pending partners", partnerService.listPending(page, size)));
    }

    @PostMapping("/{partnerId}/approve")
    public ResponseEntity<ApiResponse<PartnerResponse>> approve(@PathVariable UUID partnerId) {
        return ResponseEntity.ok(ApiResponse.success("Partner approved",
                partnerService.approve(partnerId, SecurityUtils.currentUserId())));
    }

    @PostMapping("/{partnerId}/reject")
    public ResponseEntity<ApiResponse<PartnerResponse>> reject(
            @PathVariable UUID partnerId,
            @RequestBody PartnerModerationRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Partner rejected", partnerService.reject(partnerId, req)));
    }

    @PostMapping("/{partnerId}/suspend")
    public ResponseEntity<ApiResponse<PartnerResponse>> suspend(@PathVariable UUID partnerId) {
        return ResponseEntity.ok(ApiResponse.success("Partner suspended", partnerService.suspend(partnerId)));
    }
}
